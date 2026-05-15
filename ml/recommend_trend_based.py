#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
基于趋势预测结果的个性化推荐（可运行）。

维度：运动计划、强度档位、饮食原则、风险提示。
输入：当前特征 + predict_trend_6m 的输出 dict。
输出：结构化建议列表（可对接 recommendation_results 或 API）。
"""
from __future__ import annotations

import json
from dataclasses import asdict, dataclass
from typing import Any

from recommendation_engine import (
    PROFILE_ENDURANCE,
    PROFILE_MAINTAIN,
    PROFILE_RISK,
    PROFILE_STRENGTH,
    PROFILE_WEIGHT,
    RecommendationItem,
)


@dataclass
class TrendRec:
    category: str
    title: str
    detail: str
    priority: int
    risk_flag: bool


def recommend_from_trend(
    current: dict[str, Any],
    trend: dict[str, Any],
) -> list[TrendRec]:
    """
    current: height_cm, weight_kg, bmi, vital_capacity_ml, speed_agility_score,
             flex_strength_score, run_1000m_seconds, score_grade
    trend: predict_trend_6m.predict_row 的返回
    """
    recs: list[TrendRec] = []
    bmi = float(current["bmi"])
    db = float(trend.get("delta_bmi_6m", 0))
    end_txt = str(trend.get("endurance_trend_text", ""))
    str_txt = str(trend.get("strength_trend_text", ""))
    bmi_txt = str(trend.get("bmi_trend_text", ""))

    # 运动类型与强度（1-5 档，演示规则）
    intensity = 3
    if bmi >= 28 or db > 0.4:
        intensity = 2
        recs.append(
            TrendRec(
                "运动",
                "低冲击有氧 + 体重管理",
                "每周 150 分钟中等强度有氧（快走/骑行/游泳），配合 2 次全身力量；避免突击高强度。",
                9,
                True,
            )
        )
    elif end_txt == "变差" or str_txt == "变差":
        intensity = 4
        recs.append(
            TrendRec(
                "运动",
                "耐力/力量巩固计划",
                "每周 3 次有氧（含 1 次间歇）+ 2 次力量；逐步增加跑量或配速，避免连续两天高强度。",
                8,
                False,
            )
        )
    else:
        recs.append(
            TrendRec(
                "运动",
                "维持与进阶",
                "保持当前活动量，每周 1 次阈值强度刺激即可。",
                5,
                False,
            )
        )

    # 饮食
    if bmi >= 24 or db > 0.2:
        recs.append(
            TrendRec(
                "饮食",
                "控制能量密度",
                "主食粗细搭配，增加蔬菜与优质蛋白；限制含糖饮料与夜宵；与 6 个月 BMI 预测上升风险联动控制。",
                8,
                db > 0.3,
            )
        )
    else:
        recs.append(
            TrendRec(
                "饮食",
                "均衡维持",
                "三餐规律，蛋白每公斤体重 1.2–1.6g；训练日略增加碳水。",
                4,
                False,
            )
        )

    # 风险
    risks = []
    if db > 0.35:
        risks.append("预测 6 个月 BMI 上升幅度偏大，建议结合膳食与有氧干预并复测。")
    if end_txt == "变差":
        risks.append("耐力指标呈下滑趋势，建议排查作息、训练量与恢复，并安排 8–12 周周期化训练。")
    if str_txt == "变差":
        risks.append("力量相关成绩走弱，可增加复合动作力量课与蛋白质摄入。")
    if risks:
        recs.append(
            TrendRec(
                "风险提示",
                "趋势预警",
                " ".join(risks),
                9,
                True,
            )
        )

    recs.append(
        TrendRec(
            "强度档位",
            f"建议训练强度 {intensity}/5",
            "强度依据 BMI、预测 BMI 变化与耐力/力量趋势综合规则生成；个体有基础疾病需遵医嘱。",
            3,
            False,
        )
    )
    return recs


def _clamp_trend_score(x: float) -> float:
    return float(max(0.55, min(0.93, x)))


def infer_trend_health_profile(current: dict[str, Any], trend: dict[str, Any]) -> str:
    bmi = float(current.get("bmi", 0) or 0)
    delta_bmi = float(trend.get("delta_bmi_6m", 0) or 0)
    endurance_bad = str(trend.get("endurance_trend_text", "")) in {"\u53d8\u5dee", "鍙樺樊"}
    strength_bad = str(trend.get("strength_trend_text", "")) in {"\u53d8\u5dee", "鍙樺樊"}
    weight_risk = bmi >= 24 or delta_bmi > 0.2

    risk_count = int(weight_risk) + int(endurance_bad) + int(strength_bad)
    if risk_count >= 2:
        return PROFILE_RISK
    if weight_risk:
        return PROFILE_WEIGHT
    if endurance_bad:
        return PROFILE_ENDURANCE
    if strength_bad:
        return PROFILE_STRENGTH
    return PROFILE_MAINTAIN


def build_trend_reason(
    recommend_type: str,
    profile_type: str,
    *,
    delta_bmi: float,
    endurance_trend_bad: bool,
    strength_trend_bad: bool,
) -> str:
    if recommend_type == "trend_diet":
        return (
            f"\u5065\u5eb7\u753b\u50cf\u4e3a{profile_type}\uff0c"
            "BMI\u73b0\u72b6\u6216\u534a\u5e74\u8d8b\u52bf\u5b58\u5728\u4f53\u91cd\u7ba1\u7406\u98ce\u9669\uff0c"
            "\u56e0\u6b64\u7ed9\u51fa\u996e\u98df\u7ba1\u7406\u5efa\u8bae\u3002"
        )
    if recommend_type == "trend_exercise":
        detail = (
            "\u8010\u529b\u8d8b\u52bf\u53d8\u5dee"
            if endurance_trend_bad
            else "BMI\u53d8\u5316\u6216\u8fd0\u52a8\u7ef4\u6301\u9700\u8981\u5173\u6ce8"
        )
        return (
            f"\u5065\u5eb7\u753b\u50cf\u4e3a{profile_type}\uff0c{detail}\uff0c"
            "\u56e0\u6b64\u63a8\u8350\u76f8\u5e94\u8fd0\u52a8\u5e72\u9884\u3002"
        )
    if recommend_type == "trend_risk":
        return (
            f"\u5065\u5eb7\u753b\u50cf\u4e3a{profile_type}\uff0c"
            f"\u534a\u5e74BMI\u9884\u6d4b\u53d8\u5316\u4e3a{delta_bmi:.2f}\uff0c"
            "\u4e14\u90e8\u5206\u8d8b\u52bf\u6307\u6807\u9700\u8981\u5173\u6ce8\uff0c\u56e0\u6b64\u751f\u6210\u8d8b\u52bf\u9884\u8b66\u3002"
        )
    if recommend_type == "trend_intensity":
        return (
            f"\u5065\u5eb7\u753b\u50cf\u4e3a{profile_type}\uff0c"
            "\u8bad\u7ec3\u5f3a\u5ea6\u6839\u636eBMI\u53d8\u5316\u3001\u8010\u529b\u548c\u529b\u91cf\u8d8b\u52bf\u7efc\u5408\u7ed9\u51fa\u3002"
        )
    return f"\u5065\u5eb7\u753b\u50cf\u4e3a{profile_type}\uff0c\u8be5\u5efa\u8bae\u7531\u8d8b\u52bf\u89c4\u5219\u751f\u6210\u3002"


def compute_trend_rec_score(
    r: TrendRec,
    *,
    delta_bmi: float,
    risk_line_count: int,
    trend_bad_lines: int,
) -> float:
    """
    趋势推荐强度：按类别基底 + 预测 BMI 变化幅度 + 风险条数叠加微调（非相似度）。
    risk_line_count：本批 recs 中 risk_flag 为 True 的条数。
    trend_bad_lines：耐力/力量趋势为「变差」的条数（0～2）。
    """
    bases = {
        "运动": 0.70,
        "饮食": 0.71,
        "风险提示": 0.73,
        "强度档位": 0.68,
    }
    base = bases.get(r.category, 0.69)
    t = 0.0
    if r.risk_flag:
        t += 0.06
    db = float(delta_bmi)
    if db > 0.4:
        t += 0.09
    elif db > 0.3:
        t += 0.07
    elif db > 0.2:
        t += 0.04
    elif db > 0.12:
        t += 0.02
    if risk_line_count >= 2 and r.risk_flag:
        t += 0.03
    if risk_line_count >= 3:
        t += 0.02
    if trend_bad_lines >= 2 and r.category == "运动":
        t += 0.03
    elif trend_bad_lines >= 1 and r.category == "强度档位":
        t += 0.02
    return _clamp_trend_score(base + t)


def trend_recs_to_recommendation_items(
    student_id: int,
    prediction_id: int | None,
    recs: list[TrendRec],
    *,
    delta_bmi: float = 0.0,
    endurance_trend_bad: bool = False,
    strength_trend_bad: bool = False,
    profile_type: str | None = None,
) -> list[RecommendationItem]:
    """转为可写入 recommendation_results 的条目，recommend_type 以 trend_ 前缀区分。"""
    type_map = {
        "运动": "trend_exercise",
        "饮食": "trend_diet",
        "风险提示": "trend_risk",
        "强度档位": "trend_intensity",
    }
    risk_line_count = sum(1 for x in recs if x.risk_flag)
    trend_bad_lines = int(bool(endurance_trend_bad)) + int(bool(strength_trend_bad))
    profile = profile_type or PROFILE_MAINTAIN
    out: list[RecommendationItem] = []
    for r in recs:
        rt = type_map.get(r.category, "trend_other")
        meta = {
            "source": "trend_6m",
            "category": r.category,
            "risk_flag": r.risk_flag,
            "profile_type": profile,
            "reason": build_trend_reason(
                rt,
                profile,
                delta_bmi=delta_bmi,
                endurance_trend_bad=endurance_trend_bad,
                strength_trend_bad=strength_trend_bad,
            ),
        }
        sc = compute_trend_rec_score(
            r,
            delta_bmi=delta_bmi,
            risk_line_count=risk_line_count,
            trend_bad_lines=trend_bad_lines,
        )
        out.append(
            RecommendationItem(
                student_id=student_id,
                prediction_id=prediction_id,
                recommend_type=rt,
                title=r.title,
                content=r.detail,
                priority=r.priority,
                score=sc,
                meta_json=meta,
                is_applied=0,
            )
        )
    return out


def main():
    from predict_trend_6m import predict_row

    current = {
        "height_cm": 175.0,
        "weight_kg": 72.0,
        "bmi": 23.5,
        "vital_capacity_ml": 3600,
        "speed_agility_score": 220,
        "flex_strength_score": 11.0,
        "run_1000m_seconds": 280,
        "score_grade": 2,
    }
    tr = predict_row(current)
    items = recommend_from_trend(current, tr)
    out = [asdict(x) for x in items]
    print(json.dumps({"trend": tr, "recommendations": out}, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
