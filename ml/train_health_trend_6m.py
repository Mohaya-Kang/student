#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
大学生健康趋势（6 个月）训练脚本

任务：在给定「当前体测特征」下，预测约 6 个月后的 BMI 变化量、耐力/力量综合趋势得分。

数据要求：需要同一学生的多期记录（含时间），脚本可先用合成数据演示流程。
真实落地：从 health_record 按 student_id + measure_date 导出面板后替换 --input。

评估指标：回归用 MAE、RMSE、R²；趋势分类用准确率/F1（若二分类「改善/变差」）。
"""
from __future__ import annotations

import argparse
import json
from pathlib import Path

import joblib
import numpy as np
import pandas as pd
from sklearn.ensemble import GradientBoostingRegressor, RandomForestRegressor
from sklearn.metrics import mean_absolute_error, mean_squared_error, r2_score
from sklearn.model_selection import train_test_split

# 与业务字段对齐（导出 CSV 列名可中英文择一，训练前统一）
COL_STUDENT = "student_id"
COL_DATE = "measure_date"  # 或 created_at
COL_HEIGHT = "height_cm"
COL_WEIGHT = "weight_kg"
COL_BMI = "bmi"
COL_VC = "vital_capacity_ml"
COL_SPEED = "speed_agility_score"
COL_STRENGTH = "flex_strength_score"  # 力量代理：柔韧力量类成绩
COL_ENDURANCE_SEC = "run_1000m_seconds"  # 耐力代理：1000米秒数（越小越好）
COL_GRADE = "score_grade"  # 评分等级：优/良/及格/不及格 或 1-4


def _synthetic_panel(n_students: int = 400, rng: np.random.Generator | None = None) -> pd.DataFrame:
    """生成演示用多期面板（约半年间隔），仅用于跑通管线。"""
    rng = rng or np.random.default_rng(42)
    rows = []
    base = pd.Timestamp("2023-09-01")
    for sid in range(1, n_students + 1):
        g = int(rng.choice([1, 2]))
        h0 = float(rng.uniform(160, 190))
        w0 = float(rng.uniform(48, 85))
        bmi0 = w0 / ((h0 / 100) ** 2)
        for wave in range(3):
            t = base + pd.DateOffset(months=wave * 6)
            noise = rng.normal(0, 0.4)
            bmi = max(15.0, bmi0 + wave * rng.normal(0.15, 0.25) + noise)
            h = h0 + rng.normal(0, 0.3)
            w = bmi * ((h / 100) ** 2)
            end_sec = int(rng.uniform(200, 340) + wave * rng.normal(2, 4))
            str_score = float(rng.uniform(8, 18) - wave * 0.1)
            spd = int(rng.uniform(180, 260))
            vc = int(rng.uniform(2800, 4500))
            grade = int(np.clip(4 - (bmi - 18) / 8 - wave * 0.2, 1, 4))
            rows.append(
                {
                    COL_STUDENT: sid,
                    COL_DATE: t,
                    COL_HEIGHT: round(h, 2),
                    COL_WEIGHT: round(w, 2),
                    COL_BMI: round(bmi, 4),
                    COL_VC: vc,
                    COL_SPEED: spd,
                    COL_STRENGTH: round(str_score, 2),
                    COL_ENDURANCE_SEC: end_sec,
                    COL_GRADE: grade,
                }
            )
    return pd.DataFrame(rows)


def build_training_table(df: pd.DataFrame, horizon_days: int = 183) -> pd.DataFrame:
    """
    为每个学生找「下一次测量」在 horizon_days 附近的记录，构造 ΔBMI、Δ耐力(秒数变化)。
    耐力：秒数下降表示变好，故 delta_endurance = future_sec - current_sec（负值=改善）。
    """
    df = df.sort_values([COL_STUDENT, COL_DATE]).copy()
    out = []
    for sid, g in df.groupby(COL_STUDENT):
        g = g.reset_index(drop=True)
        for i in range(len(g) - 1):
            cur = g.iloc[i]
            nxt = g.iloc[i + 1]
            dt = (pd.to_datetime(nxt[COL_DATE]) - pd.to_datetime(cur[COL_DATE])).days
            if abs(dt - horizon_days) > 90:
                continue
            delta_bmi = float(nxt[COL_BMI] - cur[COL_BMI])
            delta_end_sec = float(nxt[COL_ENDURANCE_SEC] - cur[COL_ENDURANCE_SEC])
            delta_strength = float(nxt[COL_STRENGTH] - cur[COL_STRENGTH])
            out.append(
                {
                    COL_STUDENT: sid,
                    "delta_bmi_6m": delta_bmi,
                    "delta_endurance_sec_6m": delta_end_sec,
                    "delta_strength_6m": delta_strength,
                    COL_HEIGHT: cur[COL_HEIGHT],
                    COL_WEIGHT: cur[COL_WEIGHT],
                    COL_BMI: cur[COL_BMI],
                    COL_VC: cur[COL_VC],
                    COL_SPEED: cur[COL_SPEED],
                    COL_STRENGTH: cur[COL_STRENGTH],
                    COL_ENDURANCE_SEC: cur[COL_ENDURANCE_SEC],
                    COL_GRADE: cur[COL_GRADE],
                }
            )
    return pd.DataFrame(out)


def train_and_save(
    df_train: pd.DataFrame,
    out_dir: Path,
    model_type: str = "gbr",
) -> None:
    out_dir.mkdir(parents=True, exist_ok=True)
    feature_cols = [
        COL_HEIGHT,
        COL_WEIGHT,
        COL_BMI,
        COL_VC,
        COL_SPEED,
        COL_STRENGTH,
        COL_ENDURANCE_SEC,
        COL_GRADE,
    ]
    X = df_train[feature_cols].astype(float)
    y_bmi = df_train["delta_bmi_6m"].values
    y_end = df_train["delta_endurance_sec_6m"].values
    y_str = df_train["delta_strength_6m"].values

    X_tr, X_te, yb_tr, yb_te, ye_tr, ye_te, ys_tr, ys_te = train_test_split(
        X, y_bmi, y_end, y_str, test_size=0.2, random_state=42
    )

    def pick_model():
        if model_type == "rf":
            return RandomForestRegressor(n_estimators=300, random_state=42, n_jobs=-1)
        return GradientBoostingRegressor(random_state=42)

    def metrics(y_true, y_pred):
        return {
            "MAE": float(mean_absolute_error(y_true, y_pred)),
            "RMSE": float(np.sqrt(mean_squared_error(y_true, y_pred))),
            "R2": float(r2_score(y_true, y_pred)),
        }

    m_bmi = pick_model()
    m_bmi.fit(X_tr, yb_tr)
    m_end = pick_model()
    m_end.fit(X_tr, ye_tr)
    m_str = pick_model()
    m_str.fit(X_tr, ys_tr)

    pred_b = m_bmi.predict(X_te)
    pred_e = m_end.predict(X_te)
    pred_s = m_str.predict(X_te)

    meta = {
        "horizon_days": 183,
        "feature_columns": feature_cols,
        "targets": ["delta_bmi_6m", "delta_endurance_sec_6m", "delta_strength_6m"],
        "metrics": {
            "bmi_delta": metrics(yb_te, pred_b),
            "endurance_sec_delta": metrics(ye_te, pred_e),
            "strength_delta": metrics(ys_te, pred_s),
        },
        "model_type": model_type,
    }

    joblib.dump(m_bmi, out_dir / "trend_bmi_delta_6m.joblib")
    joblib.dump(m_end, out_dir / "trend_endurance_sec_delta_6m.joblib")
    joblib.dump(m_str, out_dir / "trend_strength_delta_6m.joblib")
    joblib.dump(feature_cols, out_dir / "trend_feature_columns.joblib")
    (out_dir / "trend_model_meta.json").write_text(
        json.dumps(meta, ensure_ascii=False, indent=2), encoding="utf-8"
    )
    print(json.dumps(meta, ensure_ascii=False, indent=2))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--input", type=Path, default=None, help="多期体测 CSV；不提供则生成合成数据")
    ap.add_argument("-o", "--out-dir", type=Path, default=None)
    ap.add_argument("--model-type", choices=["gbr", "rf"], default="gbr")
    args = ap.parse_args()

    out_dir = args.out_dir or (Path(__file__).resolve().parent.parent / "dataset" / "models" / "trend_6m")
    if args.input and args.input.exists():
        raw = pd.read_csv(args.input, encoding="utf-8-sig")
        raw[COL_DATE] = pd.to_datetime(raw[COL_DATE])
    else:
        print("[提示] 未提供 --input，使用合成多期数据演示。")
        raw = _synthetic_panel()

    tbl = build_training_table(raw)
    if len(tbl) < 30:
        print(f"[警告] 有效样本仅 {len(tbl)} 条，指标可能不稳定；请补充真实多期数据。")
    train_and_save(tbl, out_dir, model_type=args.model_type)
    print(f"[完成] 模型已保存到: {out_dir}")


if __name__ == "__main__":
    main()
