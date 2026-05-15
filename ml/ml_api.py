#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
本地 ML 服务：随机森林预测 1000 米秒数 + 规则引擎写入推荐表。

启动:
  cd ml
  pip install -r requirements.txt
  uvicorn ml_api:app --host 127.0.0.1 --port 5050

环境变量（与 Spring 库一致时推荐写入推荐）:
  ML_MODEL_DIR=../dataset/models
  MYSQL_HOST MYSQL_PORT MYSQL_USER MYSQL_PASSWORD MYSQL_DATABASE
"""
from __future__ import annotations

import os
from dataclasses import asdict
from pathlib import Path

import joblib
import pandas as pd
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

from recommendation_engine import (
    PredictionContext,
    generate_recommendations,
    save_recommendations_to_db,
)
from predict_trend_6m import predict_row
from recommend_trend_based import (
    infer_trend_health_profile,
    recommend_from_trend,
    trend_recs_to_recommendation_items,
)

MODEL_DIR = Path(
    os.environ.get(
        "ML_MODEL_DIR",
        str(Path(__file__).resolve().parent.parent / "dataset" / "models"),
    )
)

app = FastAPI(title="Student Health ML", version="1.0.0")

_model = None
_feature_cols: list[str] | None = None


def _load_artifacts():
    global _model, _feature_cols
    if _model is None:
        primary = MODEL_DIR / "health_model_primary.joblib"
        cols_path = MODEL_DIR / "feature_columns.joblib"
        if not primary.exists():
            raise FileNotFoundError(f"未找到主模型: {primary}，请先运行 train_health_trend_model.py")
        if not cols_path.exists():
            raise FileNotFoundError(f"未找到特征列: {cols_path}")
        _model = joblib.load(primary)
        _feature_cols = list(joblib.load(cols_path))
    return _model, _feature_cols


def _seconds_to_label_risk(sec: float) -> tuple[str, float]:
    if sec >= 300:
        return "有氧能力_需加强", 0.65
    if sec >= 260:
        return "有氧能力_一般", 0.45
    return "有氧能力_良好", 0.25


class PredictIn(BaseModel):
    gender: int = Field(..., description="1男 2女")
    height_cm: float
    weight_kg: float
    vital_capacity_ml: int
    flex_strength_score: float
    speed_agility_score: int
    bmi: float | None = None


class PredictOut(BaseModel):
    predicted_run_1000m_seconds: float
    predicted_label: str
    predicted_score: float
    model_name: str = "health_model_primary"
    model_version: str = "1.0.0"


class TrendFeatureIn(BaseModel):
    """与 train_health_trend_6m / predict_trend_6m 特征一致"""

    height_cm: float
    weight_kg: float
    bmi: float
    vital_capacity_ml: int
    speed_agility_score: int
    flex_strength_score: float
    run_1000m_seconds: float
    score_grade: int = 3


class TrendRecommendSaveIn(BaseModel):
    student_id: int
    prediction_id: int
    current: dict
    trend: dict
    save_to_db: bool = True


class RecommendIn(BaseModel):
    student_id: int
    prediction_id: int
    predicted_label: str = ""
    predicted_score: float | None = None
    model_name: str = "heuristic_v1"
    model_version: str = "1.0.0"
    bmi: float | None = None
    run_1000m_seconds: float | None = None
    predicted_run_1000m_seconds: float | None = None
    vital_capacity_ml: int | None = None
    flex_strength_score: float | None = None
    speed_agility_score: int | None = None
    gender: int | None = None
    save_to_db: bool = True


@app.get("/")
def root():
    """浏览器访问根路径时的说明（业务接口均为 POST/GET 子路径）。"""
    return {
        "service": "Student Health ML API",
        "message": "服务已启动。健康检查请访问 /health；有氧预测 POST /ml/predict；趋势预测 POST /ml/trend/predict。",
        "health": "/health",
    }


@app.get("/health")
def health():
    return {"status": "ok", "model_dir": str(MODEL_DIR)}


@app.post("/ml/predict", response_model=PredictOut)
def predict(inp: PredictIn):
    try:
        model, cols = _load_artifacts()
    except FileNotFoundError as e:
        raise HTTPException(503, str(e)) from e

    h, w = inp.height_cm, inp.weight_kg
    bmi = inp.bmi
    if bmi is None and h and w:
        bmi = w / ((h / 100.0) ** 2)
    if bmi is None:
        raise HTTPException(400, "无法计算 BMI，请提供 bmi 或有效身高体重")

    w_safe = max(float(w), 0.1)
    vc_per_kg = inp.vital_capacity_ml / w_safe

    row = {
        "性别": inp.gender,
        "身高": h,
        "体重": w,
        "肺活量": inp.vital_capacity_ml,
        "柔韧力量类项目成绩": inp.flex_strength_score,
        "速度灵巧类项目成绩": inp.speed_agility_score,
        "bmi": round(float(bmi), 4),
        "vc_per_kg": round(float(vc_per_kg), 4),
    }
    X = pd.DataFrame([row], columns=cols)
    pred_sec = float(model.predict(X)[0])
    label, risk = _seconds_to_label_risk(pred_sec)
    return PredictOut(
        predicted_run_1000m_seconds=pred_sec,
        predicted_label=label,
        predicted_score=risk,
    )


@app.post("/ml/trend/predict")
def trend_predict(inp: TrendFeatureIn):
    """约 6 个月 BMI / 耐力 / 力量变化趋势（需已训练 trend_6m 模型）。"""
    row = inp.model_dump()
    try:
        return predict_row(row)
    except FileNotFoundError as e:
        raise HTTPException(503, str(e)) from e
    except Exception as e:
        raise HTTPException(500, f"趋势预测失败: {e}") from e


@app.post("/ml/trend/recommend-save")
def trend_recommend_save(inp: TrendRecommendSaveIn):
    """基于趋势结果生成推荐并写入 recommendation_results。"""
    recs = recommend_from_trend(inp.current, inp.trend)
    db = float(inp.trend.get("delta_bmi_6m", 0) or 0)
    end_bad = str(inp.trend.get("endurance_trend_text", "")) == "变差"
    str_bad = str(inp.trend.get("strength_trend_text", "")) == "变差"
    profile = infer_trend_health_profile(inp.current, inp.trend)
    items = trend_recs_to_recommendation_items(
        inp.student_id,
        inp.prediction_id,
        recs,
        delta_bmi=db,
        endurance_trend_bad=end_bad,
        strength_trend_bad=str_bad,
        profile_type=profile,
    )
    if not inp.save_to_db:
        return {"saved": False, "items": [asdict(x) for x in items]}

    host = os.environ.get("MYSQL_HOST", "127.0.0.1")
    port = int(os.environ.get("MYSQL_PORT", "3306"))
    user = os.environ.get("MYSQL_USER", "root")
    password = os.environ.get("MYSQL_PASSWORD", "123456")
    database = os.environ.get("MYSQL_DATABASE", "student_health")

    try:
        ids = save_recommendations_to_db(
            items,
            host=host,
            port=port,
            user=user,
            password=password,
            database=database,
        )
    except Exception as e:
        raise HTTPException(500, f"写入趋势推荐失败: {e}") from e

    return {"saved": True, "count": len(ids), "ids": ids}


@app.post("/ml/recommend")
def recommend(inp: RecommendIn):
    extra: dict = {}
    if inp.predicted_run_1000m_seconds is not None:
        extra["predicted_run_1000m_seconds"] = inp.predicted_run_1000m_seconds

    ctx = PredictionContext(
        predicted_label=inp.predicted_label,
        predicted_score=inp.predicted_score,
        model_name=inp.model_name,
        model_version=inp.model_version,
        bmi=inp.bmi,
        run_1000m_seconds=inp.run_1000m_seconds,
        vital_capacity_ml=inp.vital_capacity_ml,
        flex_strength_score=inp.flex_strength_score,
        speed_agility_score=inp.speed_agility_score,
        gender=inp.gender,
        extra=extra,
    )
    items = generate_recommendations(ctx, student_id=inp.student_id, prediction_id=inp.prediction_id)
    if not inp.save_to_db:
        return {"saved": False, "count": len(items), "recommendations": [asdict(x) for x in items]}

    host = os.environ.get("MYSQL_HOST", "127.0.0.1")
    port = int(os.environ.get("MYSQL_PORT", "3306"))
    user = os.environ.get("MYSQL_USER", "root")
    password = os.environ.get("MYSQL_PASSWORD", "123456")
    database = os.environ.get("MYSQL_DATABASE", "student_health")

    try:
        ids = save_recommendations_to_db(
            items,
            host=host,
            port=port,
            user=user,
            password=password,
            database=database,
        )
    except Exception as e:
        raise HTTPException(500, f"写入推荐失败: {e}") from e

    return {"saved": True, "count": len(ids), "ids": ids}
