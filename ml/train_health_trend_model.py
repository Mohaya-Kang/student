#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
学生健康相关指标回归预测（示例：预测 1000 米成绩秒数）

【模型选择说明】
1. 随机森林回归（RandomForestRegressor）
   - 适合表格型体测特征（身高、体重、肺活量、分项成绩等），能捕捉非线性与特征交互；
   - 对缺失与尺度不敏感（配合预处理更好），可输出特征重要性，小中样本稳健。
2. XGBoost 回归（XGBRegressor）
   - 梯度提升树，在结构化数据上常比单棵决策树更强，正则化减轻过拟合；
   - 与随机森林并列作为强基线，便于对比 RMSE/MAE/R²。
3. LSTM（本脚本未实现）
   - 适用于「同一学生按时间排列的多条记录」构成的序列（如多年体测轨迹做趋势预测）；
   - 当前微观 CSV 为截面数据（每人一行、无时间轴），强行用 LSTM 需先构造序列或接入多年面板数据。
   - 若后续有「学号 + 年份」多期数据，可再增加 LSTM/GRU 分支。

依赖: pip install -r requirements.txt

示例:
  python train_health_trend_model.py -i ../dataset/processed_micro.csv -o ../dataset/models
"""

from __future__ import annotations

import argparse
import json
from pathlib import Path

import joblib
import numpy as np
import pandas as pd
from sklearn.ensemble import RandomForestRegressor
from sklearn.metrics import mean_absolute_error, mean_squared_error, r2_score
from sklearn.model_selection import train_test_split

# 与 preprocess_health_data.py 列名一致
COL_GENDER = "性别"
COL_HEIGHT = "身高"
COL_WEIGHT = "体重"
COL_VC = "肺活量"
COL_FLEX = "柔韧力量类项目成绩"
COL_SPEED = "速度灵巧类项目成绩"
COL_TARGET = "run_1000m_seconds"  # 回归目标：1000 米折算秒数（越小越好跑）


def regression_metrics(y_true: np.ndarray, y_pred: np.ndarray) -> dict[str, float]:
    return {
        "RMSE": float(np.sqrt(mean_squared_error(y_true, y_pred))),
        "MAE": float(mean_absolute_error(y_true, y_pred)),
        "R2": float(r2_score(y_true, y_pred)),
    }


def load_xy(csv_path: Path, target_col: str) -> tuple[pd.DataFrame, np.ndarray, list[str]]:
    df = pd.read_csv(csv_path, encoding="utf-8-sig")
    if target_col not in df.columns:
        raise ValueError(f"目标列不存在: {target_col}，当前列: {list(df.columns)}")

    drop_cols = {
        "班号",
        "姓名",
        "1000米",
        target_col,
    }
    # 不使用 z_/mm_ 缩放列作特征，避免与目标泄漏或重复；仅用原始数值列 + 性别
    feature_cols = [
        c
        for c in df.columns
        if c not in drop_cols
        and not str(c).startswith("z_")
        and not str(c).startswith("mm_")
    ]
    # 只保留明确用于建模的列（防止多余列混入）
    prefer = [COL_GENDER, COL_HEIGHT, COL_WEIGHT, COL_VC, COL_FLEX, COL_SPEED, "bmi", "vc_per_kg"]
    feature_cols = [c for c in prefer if c in df.columns]

    X = df[feature_cols].copy()
    for c in X.columns:
        X[c] = pd.to_numeric(X[c], errors="coerce")
    y = pd.to_numeric(df[target_col], errors="coerce").values

    mask = np.isfinite(y) & X.notna().all(axis=1).values
    X = X.loc[mask].reset_index(drop=True)
    y = y[mask]

    return X, y, feature_cols


def train_rf(X_train, y_train, X_test, y_test) -> tuple[RandomForestRegressor, dict]:
    model = RandomForestRegressor(
        n_estimators=300,
        max_depth=None,
        min_samples_leaf=2,
        random_state=42,
        n_jobs=-1,
    )
    model.fit(X_train, y_train)
    pred = model.predict(X_test)
    return model, regression_metrics(y_test, pred)


def train_xgb(X_train, y_train, X_test, y_test):
    try:
        from xgboost import XGBRegressor
    except ImportError:
        return None, {}
    model = XGBRegressor(
        n_estimators=400,
        max_depth=6,
        learning_rate=0.05,
        subsample=0.9,
        colsample_bytree=0.9,
        random_state=42,
        n_jobs=-1,
    )
    model.fit(X_train, y_train)
    pred = model.predict(X_test)
    return model, regression_metrics(y_test, pred)


def main() -> None:
    ap = argparse.ArgumentParser(description="健康指标回归训练（RF / XGBoost）")
    ap.add_argument("-i", "--input", type=Path, required=True, help="预处理后的 CSV，如 processed_micro.csv")
    ap.add_argument("-o", "--out-dir", type=Path, default=None, help="模型输出目录")
    ap.add_argument("--target", type=str, default=COL_TARGET, help="回归目标列名")
    ap.add_argument("--test-size", type=float, default=0.2)
    args = ap.parse_args()

    out_dir = args.out_dir or (args.input.parent / "models")
    out_dir.mkdir(parents=True, exist_ok=True)

    X, y, feature_names = load_xy(args.input, args.target)
    print(f"[数据] 样本数={len(y)}, 特征={feature_names}")

    X_train, X_test, y_train, y_test = train_test_split(
        X, y, test_size=args.test_size, random_state=42
    )

    rf_model, rf_metrics = train_rf(X_train, y_train, X_test, y_test)
    print("\n=== RandomForest 测试集 ===")
    for k, v in rf_metrics.items():
        print(f"  {k}: {v:.4f}")

    xgb_model, xgb_metrics = train_xgb(X_train, y_train, X_test, y_test)
    if xgb_model is not None:
        print("\n=== XGBoost 测试集 ===")
        for k, v in xgb_metrics.items():
            print(f"  {k}: {v:.4f}")
    else:
        print("\n[XGBoost] 未安装，跳过。请执行: pip install xgboost")

    # 以测试集 R² 更高者为「主模型」；若仅 RF 则保存 RF
    best_name = "random_forest"
    best_model = rf_model
    best_metrics = rf_metrics
    if xgb_model is not None and xgb_metrics.get("R2", -1) >= rf_metrics.get("R2", -1):
        best_name = "xgboost"
        best_model = xgb_model
        best_metrics = xgb_metrics

    rf_path = out_dir / "health_model_rf.joblib"
    meta_path = out_dir / "health_model_meta.json"
    joblib.dump(rf_model, rf_path)
    print(f"\n[保存] {rf_path}")

    if xgb_model is not None:
        xgb_path = out_dir / "health_model_xgb.joblib"
        joblib.dump(xgb_model, xgb_path)
        print(f"[保存] {xgb_path}")

    primary = out_dir / "health_model_primary.joblib"
    joblib.dump(best_model, primary)
    joblib.dump(feature_names, out_dir / "feature_columns.joblib")

    meta = {
        "target": args.target,
        "feature_columns": feature_names,
        "primary_model": best_name,
        "metrics_test_rf": rf_metrics,
        "metrics_test_xgb": xgb_metrics if xgb_model is not None else None,
        "metrics_primary": best_metrics,
    }
    meta_path.write_text(json.dumps(meta, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"[保存] {primary} （主模型: {best_name}）")
    print(f"[保存] {meta_path}")

    print()
    demo_predict(out_dir)


def demo_predict(model_dir: Path) -> None:
    """加载模型并预测单条样本的示例（可独立调用）。"""
    model = joblib.load(model_dir / "health_model_primary.joblib")
    cols: list[str] = joblib.load(model_dir / "feature_columns.joblib")
    # 示例：一行特征（顺序必须与训练一致）
    sample = pd.DataFrame(
        [[1, 175, 65.0, 3800, 12.0, 230, 22.0, 50.0]],
        columns=cols,
    )
    # 传入 DataFrame 与训练时一致，避免 sklearn 特征名告警
    pred = model.predict(sample)
    print("[预测示例] 输入特征行 -> 预测 run_1000m_seconds =", float(pred[0]))


if __name__ == "__main__":
    main()
