#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
加载 trend_6m 模型，对单条当前体测特征预测 6 个月后 ΔBMI、Δ耐力(秒)、Δ力量。
并给出「趋势方向」摘要（变好/变差/持平）。
"""
from __future__ import annotations

import json
from pathlib import Path

import joblib
import numpy as np
import pandas as pd

MODEL_DIR = Path(__file__).resolve().parent.parent / "dataset" / "models" / "trend_6m"


def load_bundle(model_dir: Path | None = None):
    d = model_dir or MODEL_DIR
    cols = list(joblib.load(d / "trend_feature_columns.joblib"))
    m_bmi = joblib.load(d / "trend_bmi_delta_6m.joblib")
    m_end = joblib.load(d / "trend_endurance_sec_delta_6m.joblib")
    m_str = joblib.load(d / "trend_strength_delta_6m.joblib")
    meta = json.loads((d / "trend_model_meta.json").read_text(encoding="utf-8"))
    return cols, m_bmi, m_end, m_str, meta


def predict_row(
    row: dict,
    model_dir: Path | None = None,
) -> dict:
    cols, m_bmi, m_end, m_str, meta = load_bundle(model_dir)
    X = pd.DataFrame([row], columns=cols).astype(float)
    db = float(m_bmi.predict(X)[0])
    de = float(m_end.predict(X)[0])
    ds = float(m_str.predict(X)[0])
    bmi_now = float(row["bmi"])
    bmi_future = bmi_now + db
    end_now = float(row["run_1000m_seconds"])
    end_future = end_now + de
    str_now = float(row["flex_strength_score"])
    str_future = str_now + ds

    # 耐力：秒数下降为「变好」
    end_dir = "改善" if de < -2 else ("变差" if de > 2 else "基本持平")
    str_dir = "改善" if ds > 0.15 else ("变差" if ds < -0.15 else "基本持平")
    bmi_dir = "下降(向好)" if db < -0.1 else ("上升(需关注)" if db > 0.1 else "基本持平")

    return {
        "delta_bmi_6m": round(db, 4),
        "predicted_bmi_6m": round(bmi_future, 4),
        "delta_endurance_sec_6m": round(de, 4),
        "predicted_run_1000m_seconds_6m": round(end_future, 2),
        "endurance_trend_text": end_dir,
        "delta_strength_6m": round(ds, 4),
        "predicted_flex_strength_6m": round(str_future, 4),
        "strength_trend_text": str_dir,
        "bmi_trend_text": bmi_dir,
        "horizon_months": 6,
        "meta": {"model": meta.get("model_type"), "metrics": meta.get("metrics")},
    }


if __name__ == "__main__":
    demo = {
        "height_cm": 175.0,
        "weight_kg": 68.5,
        "bmi": 22.37,
        "vital_capacity_ml": 3800,
        "speed_agility_score": 235,
        "flex_strength_score": 12.5,
        "run_1000m_seconds": 220,
        "score_grade": 3,
    }
    print(json.dumps(predict_row(demo), ensure_ascii=False, indent=2))
