#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
大学生体质健康微观数据 CSV 预处理（v2）

对齐当前数据集列:
  班号, 姓名, 性别, 身高, 体重, 肺活量, 1000米, 柔韧力量类项目成绩, 速度灵巧类项目成绩

默认编码: gb18030（与常见 Excel 导出一致；可用 --encoding 覆盖）

用法:
  python preprocess_health_data.py -i ../dataset/xxx.csv -o ../dataset/processed.csv
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path

import numpy as np
import pandas as pd
from sklearn.preprocessing import MinMaxScaler, StandardScaler

try:
    import joblib
except ImportError:
    joblib = None

# CSV 列名（与 dataset 中文件一致）
COL_CLASS = "班号"
COL_NAME = "姓名"
COL_GENDER = "性别"
COL_HEIGHT = "身高"
COL_WEIGHT = "体重"
COL_VC = "肺活量"
COL_1K = "1000米"
COL_FLEX = "柔韧力量类项目成绩"
COL_SPEED = "速度灵巧类项目成绩"

NUMERIC_FEATURES = [COL_HEIGHT, COL_WEIGHT, COL_VC, COL_FLEX, COL_SPEED]
SCALE_FEATURES = [
    COL_HEIGHT,
    COL_WEIGHT,
    "bmi",
    COL_VC,
    "run_1000m_seconds",
    COL_FLEX,
    COL_SPEED,
]

PHYSICAL_BOUNDS: dict[str, tuple[float | None, float | None]] = {
    COL_HEIGHT: (120, 230),
    COL_WEIGHT: (30, 200),
    "bmi": (12, 45),
    COL_VC: (1000, 9000),
    "run_1000m_seconds": (120, 600),
    COL_FLEX: (0, 100),
    COL_SPEED: (0, 400),
}


def parse_min_sec(s: str | float | int) -> float | np.floating:
    """将「3'25」「4'09」类字符串转为总秒数；失败返回 nan。"""
    if s is None or (isinstance(s, float) and np.isnan(s)):
        return np.nan
    t = str(s).strip()
    if not t or t.lower() == "nan":
        return np.nan
    # 3'25 或 3′25 或 3’25
    m = re.match(r"^\s*(\d+)\s*['′'′']\s*(\d{1,2})\s*$", t)
    if m:
        minutes, seconds = int(m.group(1)), int(m.group(2))
        return minutes * 60 + seconds
    m2 = re.match(r"^\s*(\d+)\s*:\s*(\d{1,2})\s*$", t)
    if m2:
        return int(m2.group(1)) * 60 + int(m2.group(2))
    return np.nan


def handle_missing(df: pd.DataFrame) -> pd.DataFrame:
    out = df.copy()
    out = out.dropna(how="all")
    if COL_CLASS in out.columns:
        out[COL_CLASS] = pd.to_numeric(out[COL_CLASS], errors="coerce")
    out = out.dropna(subset=[COL_NAME])
    out[COL_NAME] = out[COL_NAME].astype(str).str.strip()
    out = out[out[COL_NAME] != ""]

    for c in NUMERIC_FEATURES:
        if c not in out.columns:
            continue
        out[c] = pd.to_numeric(out[c], errors="coerce")
    if COL_1K in out.columns:
        out["run_1000m_seconds"] = out[COL_1K].map(parse_min_sec)

    for c in NUMERIC_FEATURES:
        if c not in out.columns:
            continue
        med = out.groupby(COL_GENDER)[c].transform("median") if COL_GENDER in out.columns else out[c]
        if COL_GENDER in out.columns:
            out[c] = out[c].fillna(med).fillna(out[c].median())
        else:
            out[c] = out[c].fillna(out[c].median())

    if "run_1000m_seconds" in out.columns:
        out["run_1000m_seconds"] = out["run_1000m_seconds"].fillna(
            out.groupby(COL_GENDER)["run_1000m_seconds"].transform("median")
            if COL_GENDER in out.columns
            else out["run_1000m_seconds"].median()
        )

    return out


def _iqr_clip(s: pd.Series, k: float = 1.5) -> pd.Series:
    x = s.dropna()
    if len(x) < 10:
        return s
    q1, q3 = x.quantile(0.25), x.quantile(0.75)
    iqr = q3 - q1
    if pd.isna(iqr) or iqr == 0:
        return s
    lo, hi = q1 - k * iqr, q3 + k * iqr
    return s.clip(lower=lo, upper=hi)


def add_bmi_and_treat_outliers(df: pd.DataFrame, use_iqr: bool = True) -> pd.DataFrame:
    out = df.copy()
    h = pd.to_numeric(out[COL_HEIGHT], errors="coerce") / 100.0
    w = pd.to_numeric(out[COL_WEIGHT], errors="coerce")
    out["bmi"] = np.where((h > 0) & h.notna(), w / (h**2), np.nan)

    cols = [COL_HEIGHT, COL_WEIGHT, "bmi", COL_VC, "run_1000m_seconds", COL_FLEX, COL_SPEED]
    for col in cols:
        if col not in out.columns:
            continue
        s = pd.to_numeric(out[col], errors="coerce")
        if col in PHYSICAL_BOUNDS:
            lo, hi = PHYSICAL_BOUNDS[col]
            if lo is not None:
                s = s.clip(lower=lo)
            if hi is not None:
                s = s.clip(upper=hi)
        if use_iqr:
            s = _iqr_clip(s)
        out[col] = s
    return out


def engineer_features(df: pd.DataFrame) -> pd.DataFrame:
    """若未来有学号/年份可在此加趋势特征；微观截面数据仅保留派生比率等。"""
    out = df.copy()
    if "run_1000m_seconds" in out.columns and COL_VC in out.columns:
        out["vc_per_kg"] = pd.to_numeric(out[COL_VC], errors="coerce") / pd.to_numeric(
            out[COL_WEIGHT], errors="coerce"
        ).replace(0, np.nan)
    return out


def fit_scalers(df: pd.DataFrame, feature_cols: list[str], scaler_dir: Path | None) -> pd.DataFrame:
    cols = [c for c in feature_cols if c in df.columns]
    if not cols:
        return df
    X = df[cols].astype(float).values
    std = StandardScaler()
    mm = MinMaxScaler((0, 1))
    z = std.fit_transform(X)
    m = mm.fit_transform(X)
    out = df.copy()
    for i, c in enumerate(cols):
        out[f"z_{c}"] = z[:, i]
        out[f"mm_{c}"] = m[:, i]
    if scaler_dir and joblib is not None:
        scaler_dir.mkdir(parents=True, exist_ok=True)
        joblib.dump(std, scaler_dir / "standard_scaler.joblib")
        joblib.dump(mm, scaler_dir / "minmax_scaler.joblib")
        joblib.dump(cols, scaler_dir / "scaler_columns.joblib")
        (scaler_dir / "scaler_meta.json").write_text(
            json.dumps({"columns": cols}, ensure_ascii=False, indent=2), encoding="utf-8"
        )
        print(f"[缩放] 已保存至 {scaler_dir}")
    return out


def try_read_csv(path: Path, encoding: str) -> pd.DataFrame:
    last_err = None
    for enc in (encoding, "gb18030", "utf-8-sig", "utf-8"):
        try:
            return pd.read_csv(path, encoding=enc)
        except UnicodeDecodeError as e:
            last_err = e
            continue
    raise last_err  # type: ignore[misc]


def main() -> None:
    ap = argparse.ArgumentParser(description="体质健康微观 CSV 预处理 v2")
    ap.add_argument("-i", "--input", type=Path, required=True)
    ap.add_argument("-o", "--output", type=Path, default=None)
    ap.add_argument("--encoding", default="gb18030")
    ap.add_argument("--scaler-dir", type=Path, default=None)
    ap.add_argument("--no-iqr", action="store_true")
    args = ap.parse_args()

    if not args.input.is_file():
        print("文件不存在:", args.input, file=sys.stderr)
        sys.exit(1)

    out_path = args.output or (args.input.parent / f"processed_{args.input.name}")

    df = try_read_csv(args.input, args.encoding)
    print(f"[读取] {df.shape[0]} 行, {df.shape[1]} 列")

    df = handle_missing(df)
    df = add_bmi_and_treat_outliers(df, use_iqr=not args.no_iqr)
    df = engineer_features(df)

    scaler_dir = args.scaler_dir or (args.input.parent / "artifacts")
    scale_cols = [c for c in SCALE_FEATURES if c in df.columns]
    df = fit_scalers(df, scale_cols, scaler_dir)

    out_path.parent.mkdir(parents=True, exist_ok=True)
    df.to_csv(out_path, index=False, encoding="utf-8-sig")
    print(f"[完成] {out_path} 列数={len(df.columns)}")


if __name__ == "__main__":
    main()
