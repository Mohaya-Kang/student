#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
个性化健康推荐模块：规则引擎 + 预测结果 -> 运动/饮食建议 -> 可选写入 MySQL `recommendation_results`。

运行示例（仅生成 JSON，不写库）:
  python recommendation_engine.py --dry-run

写入数据库（需安装 pymysql，并设置环境变量或参数）:
  set MYSQL_HOST=127.0.0.1
  set MYSQL_USER=root
  set MYSQL_PASSWORD=secret
  set MYSQL_DATABASE=health_db
  python recommendation_engine.py --student-id 1 --prediction-id 10

或:
  python recommendation_engine.py --mysql-host 127.0.0.1 --mysql-user root --mysql-password secret --mysql-db health_db --student-id 1
"""

from __future__ import annotations

import argparse
import json
import os
from dataclasses import asdict, dataclass, field
from pathlib import Path
from datetime import datetime
from typing import Any, Callable

# ---------------------------------------------------------------------------
# 数据结构
# ---------------------------------------------------------------------------


@dataclass
class PredictionContext:
    """与 `prediction_results` / 业务对齐的预测上下文。"""

    predicted_label: str = ""  # 如: 有氧能力_需加强 / 综合_良好
    predicted_score: float | None = None  # 0~1 风险或健康分，视业务定义
    model_name: str = "health_model_primary"
    model_version: str = "1.0.0"

    # 可选：来自 health_record 的快照，供规则使用
    bmi: float | None = None
    run_1000m_seconds: float | None = None
    vital_capacity_ml: int | None = None
    flex_strength_score: float | None = None
    speed_agility_score: int | None = None
    gender: int | None = None  # 1男 2女

    extra: dict[str, Any] = field(default_factory=dict)


@dataclass
class RecommendationItem:
    """单条推荐，对应表 `recommendation_results` 一行（不含 id/created_at）。"""

    student_id: int
    prediction_id: int | None
    recommend_type: str  # exercise / diet / habit / mental
    title: str
    content: str
    priority: int = 5
    score: float | None = None
    meta_json: dict[str, Any] | None = None
    is_applied: int = 0


# ---------------------------------------------------------------------------
# 推荐内容模板（示例：每日运动 / 饮食计划）
# ---------------------------------------------------------------------------

EXERCISE_PLAN_AEROBIC = {
    "title": "每周有氧提升计划（示例）",
    "daily_outline": [
        {"day": "周一", "activity": "慢跑或快走", "duration_min": 30, "note": "心率控制在最大心率的 60%~70%"},
        {"day": "周三", "activity": "慢跑 + 间歇跑", "duration_min": 35, "note": "间歇 1 分钟快跑 + 2 分钟恢复 × 6 组"},
        {"day": "周五", "activity": "游泳或骑行", "duration_min": 40, "note": "低冲击关节友好"},
        {"day": "周日", "activity": "长距离慢跑", "duration_min": 45, "note": "保持可对话强度"},
    ],
    "warmup": "运动前 5~8 分钟动态热身（关节活动 + 慢跑）",
    "cooldown": "运动后 5 分钟拉伸",
}

EXERCISE_PLAN_FLEX = {
    "title": "柔韧与力量强化（示例）",
    "daily_outline": [
        {"day": "周二", "activity": "坐位体前屈专项 + 核心", "duration_min": 25},
        {"day": "周四", "activity": "引体/仰卧 + 平板支撑", "duration_min": 30},
        {"day": "周六", "activity": "瑜伽或拉伸课", "duration_min": 40},
    ],
}

DIET_PLAN_BMI = {
    "title": "饮食控制示例（高 BMI）",
    "breakfast": "燕麦 + 低脂奶 + 水煮蛋 1 个；少糖",
    "lunch": "米饭半碗 + 清炒蔬菜 + 去皮鸡肉/鱼；少油",
    "dinner": "杂粮/薯类 + 豆腐/瘦肉 + 大量蔬菜；睡前 3 小时不加餐",
    "snack": "水果 1 份或原味坚果一小把",
    "hydration": "每日饮水 1.5~2 L，少含糖饮料",
}

DIET_PLAN_GENERAL = {
    "title": "均衡饮食示例（维持）",
    "breakfast": "全麦 + 蛋白质（蛋/奶/豆）+ 蔬果",
    "lunch": "主食 + 优质蛋白 + 两份蔬菜",
    "dinner": "清淡为主，控制碳水比例",
    "note": "三餐规律，避免长期节食",
}


def format_exercise_plan_text(plan: dict) -> str:
    """将运动计划 dict 转为列表页可读的多行中文。"""
    lines: list[str] = []
    if plan.get("title"):
        lines.append(str(plan["title"]))
    for row in plan.get("daily_outline") or []:
        if not isinstance(row, dict):
            continue
        day = row.get("day", "")
        act = row.get("activity", "")
        dm = row.get("duration_min")
        note = row.get("note", "")
        seg = f"· {day}：{act}"
        if dm is not None:
            seg += f"，约 {int(dm)} 分钟"
        if note:
            seg += f"。{note}"
        lines.append(seg)
    if plan.get("warmup"):
        lines.append(f"热身：{plan['warmup']}")
    if plan.get("cooldown"):
        lines.append(f"放松：{plan['cooldown']}")
    return "\n".join(lines) if lines else ""


def format_diet_plan_text(plan: dict) -> str:
    """饮食计划 dict -> 可读正文。"""
    order = [
        ("breakfast", "早餐"),
        ("lunch", "午餐"),
        ("dinner", "晚餐"),
        ("snack", "加餐"),
        ("hydration", "饮水"),
        ("note", "提示"),
    ]
    lines: list[str] = []
    for key, label in order:
        if plan.get(key):
            lines.append(f"{label}：{plan[key]}")
    return "\n".join(lines)


def format_habit_tips_text(tips: dict) -> str:
    labels = {"sleep": "睡眠", "screen": "屏幕与蓝光", "steps": "日常活动"}
    lines = []
    for k, v in tips.items():
        lines.append(f"· {labels.get(k, k)}：{v}")
    return "\n".join(lines)


def format_fallback_activity_text(d: dict) -> str:
    lines = []
    if d.get("daily"):
        lines.append(f"· 活动建议：{d['daily']}")
    if d.get("stretch"):
        lines.append(f"· 久坐与放松：{d['stretch']}")
    return "\n".join(lines)


# ---------------------------------------------------------------------------
# 规则引擎
# ---------------------------------------------------------------------------

RuleFn = Callable[[PredictionContext], bool]


@dataclass
class Rule:
    rule_id: str
    description: str
    when: RuleFn
    build: Callable[[PredictionContext], list[RecommendationItem]]


def _clamp01(x: float) -> float:
    return float(max(0.0, min(1.0, x)))


def _risk_from_context(ctx: PredictionContext) -> float:
    """粗粒度风险分 0~1，越大越需干预。无预测分时用体测启发式。"""
    if ctx.predicted_score is not None:
        return _clamp01(float(ctx.predicted_score))
    r = 0.2
    if ctx.bmi is not None:
        if ctx.bmi >= 28:
            r += 0.35
        elif ctx.bmi >= 24:
            r += 0.15
    if ctx.run_1000m_seconds is not None:
        # 越慢（秒越大）耐力越差
        if ctx.run_1000m_seconds >= 300:
            r += 0.35
        elif ctx.run_1000m_seconds >= 260:
            r += 0.2
    if ctx.vital_capacity_ml is not None and ctx.vital_capacity_ml < 2800:
        r += 0.1
    return _clamp01(r)


PROFILE_WEIGHT = "\u4f53\u91cd\u7ba1\u7406\u578b"
PROFILE_ENDURANCE = "\u8010\u529b\u63d0\u5347\u578b"
PROFILE_STRENGTH = "\u529b\u91cf\u67d4\u97e7\u578b"
PROFILE_RISK = "\u7efc\u5408\u98ce\u9669\u578b"
PROFILE_MAINTAIN = "\u7ef4\u6301\u6539\u5584\u578b"


def infer_health_profile(ctx: PredictionContext) -> dict[str, Any]:
    """Lightweight health profile used for explainable recommendation display."""
    tags: list[str] = []
    bmi_high = ctx.bmi is not None and float(ctx.bmi) >= 24
    endurance_weak = ctx.run_1000m_seconds is not None and float(ctx.run_1000m_seconds) >= 270
    flex_weak = ctx.flex_strength_score is not None and float(ctx.flex_strength_score) < 10
    risk_high = _risk_from_context(ctx) >= 0.65

    if bmi_high:
        tags.append("BMI\u504f\u9ad8")
    if endurance_weak:
        tags.append("\u8010\u529b\u6307\u6807\u504f\u5f31")
    if flex_weak:
        tags.append("\u67d4\u97e7\u529b\u91cf\u504f\u5f31")
    if risk_high:
        tags.append("\u7efc\u5408\u98ce\u9669\u504f\u9ad8")

    risk_count = int(bmi_high) + int(endurance_weak) + int(flex_weak) + int(risk_high)
    if risk_count >= 2:
        profile_type = PROFILE_RISK
    elif bmi_high:
        profile_type = PROFILE_WEIGHT
    elif endurance_weak:
        profile_type = PROFILE_ENDURANCE
    elif flex_weak:
        profile_type = PROFILE_STRENGTH
    else:
        profile_type = PROFILE_MAINTAIN
        tags.append("\u4e3b\u8981\u6307\u6807\u76f8\u5bf9\u7a33\u5b9a")

    return {"type": profile_type, "tags": tags}


def build_recommendation_reason(ctx: PredictionContext, item: RecommendationItem, profile: dict[str, Any]) -> str:
    profile_type = str(profile.get("type") or PROFILE_MAINTAIN)
    meta = item.meta_json or {}
    rule = meta.get("rule")
    if rule == "aerobic_weak":
        return (
            f"\u5065\u5eb7\u753b\u50cf\u4e3a{profile_type}\uff0c"
            "1000\u7c73\u6210\u7ee9\u6216\u9884\u6d4b\u6709\u6c27\u98ce\u9669\u63d0\u793a\u8010\u529b\u9700\u8981\u5173\u6ce8\uff0c"
            "\u56e0\u6b64\u4f18\u5148\u7ed9\u51fa\u6709\u6c27\u8bad\u7ec3\u5efa\u8bae\u3002"
        )
    if rule == "flex_weak":
        return (
            f"\u5065\u5eb7\u753b\u50cf\u4e3a{profile_type}\uff0c"
            "\u67d4\u97e7\u529b\u91cf\u6210\u7ee9\u504f\u4f4e\uff0c\u56e0\u6b64\u63a8\u8350\u589e\u52a0\u62c9\u4f38\u3001"
            "\u6838\u5fc3\u548c\u529b\u91cf\u8bad\u7ec3\u3002"
        )
    if rule == "bmi_diet":
        return (
            f"\u5065\u5eb7\u753b\u50cf\u4e3a{profile_type}\uff0c"
            "BMI\u5904\u4e8e\u9700\u8981\u7ba1\u7406\u7684\u533a\u95f4\uff0c\u56e0\u6b64\u7ed9\u51fa\u996e\u98df\u548c\u4f53\u91cd\u7ba1\u7406\u5efa\u8bae\u3002"
        )
    if rule == "risk_habit":
        return (
            f"\u5065\u5eb7\u753b\u50cf\u4e3a{profile_type}\uff0c"
            "\u7efc\u5408\u98ce\u9669\u5206\u503c\u8fbe\u5230\u5e72\u9884\u9608\u503c\uff0c\u56e0\u6b64\u8865\u5145\u4f5c\u606f\u548c\u65e5\u5e38\u6d3b\u52a8\u5efa\u8bae\u3002"
        )
    return (
        f"\u5065\u5eb7\u753b\u50cf\u4e3a{profile_type}\uff0c"
        "\u5f53\u524d\u4e3b\u8981\u6307\u6807\u98ce\u9669\u8f83\u4f4e\uff0c\u56e0\u6b64\u7ed9\u51fa\u57fa\u7840\u6d3b\u52a8\u7ef4\u6301\u5efa\u8bae\u3002"
    )


def attach_profile_and_reasons(items: list[RecommendationItem], ctx: PredictionContext) -> None:
    profile = infer_health_profile(ctx)
    for item in items:
        meta = dict(item.meta_json or {})
        meta.setdefault("profile_type", profile["type"])
        meta.setdefault("profile_tags", profile["tags"])
        meta.setdefault("reason", build_recommendation_reason(ctx, item, profile))
        item.meta_json = meta


def score_for_aerobic_rec(ctx: PredictionContext) -> float:
    """有氧类推荐强度：1000 米越慢、预测风险越高则略调高（约 0.68～0.92）。"""
    base = 0.68
    bonus = 0.0
    if ctx.run_1000m_seconds is not None:
        s = float(ctx.run_1000m_seconds)
        if s >= 320:
            bonus += 0.14
        elif s >= 300:
            bonus += 0.11
        elif s >= 280:
            bonus += 0.07
        elif s >= 270:
            bonus += 0.04
    if ctx.predicted_score is not None:
        ps = float(ctx.predicted_score)
        if ps >= 0.65:
            bonus += 0.08
        elif ps >= 0.5:
            bonus += 0.05
        elif ps >= 0.4:
            bonus += 0.03
    return _clamp01(base + bonus)


def score_for_flex_rec(ctx: PredictionContext) -> float:
    """柔韧力量类：成绩越低、标签命中则略调高（约 0.60～0.88）。"""
    base = 0.60
    bonus = 0.0
    if ctx.flex_strength_score is not None:
        fs = float(ctx.flex_strength_score)
        if fs < 8:
            bonus += 0.12
        elif fs < 10:
            bonus += 0.08
        elif fs < 11:
            bonus += 0.04
    if "柔韧" in ctx.predicted_label or "力量" in ctx.predicted_label:
        bonus += 0.04
    return _clamp01(base + bonus)


def score_for_diet_rec(ctx: PredictionContext) -> float:
    """饮食类：BMI 越高略调高（约 0.62～0.90）。"""
    base = 0.62
    bonus = 0.0
    if ctx.bmi is not None:
        b = float(ctx.bmi)
        if b >= 30:
            bonus += 0.16
        elif b >= 28:
            bonus += 0.12
        elif b >= 26:
            bonus += 0.08
        elif b >= 24:
            bonus += 0.04
    return _clamp01(base + bonus)


def score_for_habit_rec(ctx: PredictionContext) -> float:
    """习惯类：与综合风险分单调相关（约 0.42～0.80）。"""
    r = _risk_from_context(ctx)
    return _clamp01(0.42 + 0.38 * r)


def score_for_fallback_rec() -> float:
    return 0.36


def rule_aerobic_weak(ctx: PredictionContext) -> bool:
    if "有氧" in ctx.predicted_label or "耐力" in ctx.predicted_label:
        return True
    if ctx.run_1000m_seconds is not None and ctx.run_1000m_seconds >= 270:
        return True
    return False


def build_aerobic_recs(ctx: PredictionContext, student_id: int, prediction_id: int | None) -> list[RecommendationItem]:
    meta = {"plan": EXERCISE_PLAN_AEROBIC, "rule": "aerobic_weak"}
    body = format_exercise_plan_text(EXERCISE_PLAN_AEROBIC)
    return [
        RecommendationItem(
            student_id=student_id,
            prediction_id=prediction_id,
            recommend_type="exercise",
            title="有氧耐力提升（规则：长跑/预测偏弱）",
            content=body,
            priority=8,
            score=score_for_aerobic_rec(ctx),
            meta_json=meta,
        )
    ]


def rule_flex_weak(ctx: PredictionContext) -> bool:
    if ctx.flex_strength_score is not None and ctx.flex_strength_score < 10:
        return True
    if "柔韧" in ctx.predicted_label or "力量" in ctx.predicted_label:
        return True
    return False


def build_flex_recs(ctx: PredictionContext, student_id: int, prediction_id: int | None) -> list[RecommendationItem]:
    meta = {"plan": EXERCISE_PLAN_FLEX, "rule": "flex_weak"}
    return [
        RecommendationItem(
            student_id=student_id,
            prediction_id=prediction_id,
            recommend_type="exercise",
            title="柔韧与力量强化",
            content=format_exercise_plan_text(EXERCISE_PLAN_FLEX),
            priority=6,
            score=score_for_flex_rec(ctx),
            meta_json=meta,
        )
    ]


def rule_bmi_high(ctx: PredictionContext) -> bool:
    return ctx.bmi is not None and ctx.bmi >= 24


def build_diet_recs(ctx: PredictionContext, student_id: int, prediction_id: int | None) -> list[RecommendationItem]:
    plan = DIET_PLAN_BMI if (ctx.bmi is not None and ctx.bmi >= 28) else DIET_PLAN_GENERAL
    meta = {"plan": plan, "rule": "bmi_diet"}
    return [
        RecommendationItem(
            student_id=student_id,
            prediction_id=prediction_id,
            recommend_type="diet",
            title=plan["title"],
            content=format_diet_plan_text(plan),
            priority=7 if ctx.bmi and ctx.bmi >= 28 else 4,
            score=score_for_diet_rec(ctx),
            meta_json=meta,
        )
    ]


def rule_habit(ctx: PredictionContext) -> bool:
    return _risk_from_context(ctx) >= 0.45


def build_habit_recs(ctx: PredictionContext, student_id: int, prediction_id: int | None) -> list[RecommendationItem]:
    tips = {
        "sleep": "尽量 23:00 前入睡，保证 7h+",
        "screen": "睡前 1h 减少屏幕蓝光",
        "steps": "非运动日每日步数 ≥ 6000",
    }
    return [
        RecommendationItem(
            student_id=student_id,
            prediction_id=prediction_id,
            recommend_type="habit",
            title="日常习惯（久坐/作息）",
            content=format_habit_tips_text(tips),
            priority=5,
            score=score_for_habit_rec(ctx),
            meta_json={"tips": tips, "rule": "risk_habit"},
        )
    ]


DEFAULT_RULES: list[tuple[RuleFn, Callable[..., list[RecommendationItem]]]] = [
    (rule_aerobic_weak, build_aerobic_recs),
    (rule_flex_weak, build_flex_recs),
    (rule_bmi_high, build_diet_recs),
    (rule_habit, build_habit_recs),
]


def generate_recommendations(
    ctx: PredictionContext,
    student_id: int,
    prediction_id: int | None = None,
    rules: list[tuple[RuleFn, Callable[..., list[RecommendationItem]]]] | None = None,
) -> list[RecommendationItem]:
    """按顺序匹配规则，命中则追加推荐（可重复类型，由业务决定是否去重）。"""
    rules = rules or DEFAULT_RULES
    out: list[RecommendationItem] = []
    for when, builder in rules:
        if when(ctx):
            out.extend(builder(ctx, student_id, prediction_id))
    if not out:
        out.append(
            RecommendationItem(
                student_id=student_id,
                prediction_id=prediction_id,
                recommend_type="exercise",
                title="维持现状：基础活动建议",
                content=format_fallback_activity_text(
                    {"daily": "每日 30 分钟中等强度活动", "stretch": "久坐每小时起身 3~5 分钟"}
                ),
                priority=3,
                score=score_for_fallback_rec(),
                meta_json={"rule": "default_fallback"},
            )
        )
    attach_profile_and_reasons(out, ctx)
    return out


# ---------------------------------------------------------------------------
# 写入 MySQL
# ---------------------------------------------------------------------------


def save_recommendations_to_db(
    items: list[RecommendationItem],
    *,
    host: str,
    port: int,
    user: str,
    password: str,
    database: str,
) -> list[int]:
    """插入 `recommendation_results`，返回新主键 id 列表。"""
    try:
        import pymysql
    except ImportError as e:
        raise RuntimeError("请安装 pymysql: pip install pymysql") from e

    conn = pymysql.connect(
        host=host,
        port=port,
        user=user,
        password=password,
        database=database,
        charset="utf8mb4",
        cursorclass=pymysql.cursors.DictCursor,
    )
    ids: list[int] = []
    sql = """
    INSERT INTO recommendation_results
      (student_id, prediction_id, recommend_type, title, content, priority, score, meta_json, is_applied)
    VALUES
      (%s, %s, %s, %s, %s, %s, %s, %s, %s)
    """
    try:
        with conn.cursor() as cur:
            for it in items:
                meta = it.meta_json
                meta_str = json.dumps(meta, ensure_ascii=False) if meta is not None else None
                cur.execute(
                    sql,
                    (
                        it.student_id,
                        it.prediction_id,
                        it.recommend_type,
                        it.title,
                        it.content,
                        it.priority,
                        it.score,
                        meta_str,
                        it.is_applied,
                    ),
                )
                ids.append(int(cur.lastrowid))
        conn.commit()
    finally:
        conn.close()
    return ids


def items_to_json_dict(items: list[RecommendationItem], inserted_ids: list[int] | None = None) -> dict[str, Any]:
    """便于前端/日志的完整 JSON 结构。"""
    recs = []
    for i, it in enumerate(items):
        d = asdict(it)
        if inserted_ids and i < len(inserted_ids):
            d["id"] = inserted_ids[i]
        if d.get("meta_json") is not None:
            pass
        recs.append(d)
    return {
        "generated_at": datetime.now().isoformat(timespec="seconds"),
        "count": len(recs),
        "recommendations": recs,
    }


def demo_context() -> PredictionContext:
    return PredictionContext(
        predicted_label="有氧能力_需加强",
        predicted_score=0.62,
        bmi=28.5,
        run_1000m_seconds=295.0,
        vital_capacity_ml=3200,
        flex_strength_score=8.5,
        speed_agility_score=200,
        gender=1,
    )


def main() -> None:
    ap = argparse.ArgumentParser(description="健康推荐引擎")
    ap.add_argument("--dry-run", action="store_true", help="只输出 JSON，不写数据库")
    ap.add_argument("--student-id", type=int, default=1)
    ap.add_argument("--prediction-id", type=int, default=None)
    ap.add_argument("--out-json", type=str, default=None, help="将结果写入该 JSON 文件")
    ap.add_argument("--mysql-host", default=os.environ.get("MYSQL_HOST", "127.0.0.1"))
    ap.add_argument("--mysql-port", type=int, default=int(os.environ.get("MYSQL_PORT", "3306")))
    ap.add_argument("--mysql-user", default=os.environ.get("MYSQL_USER", "root"))
    ap.add_argument("--mysql-password", default=os.environ.get("MYSQL_PASSWORD", ""))
    ap.add_argument("--mysql-db", default=os.environ.get("MYSQL_DATABASE", "student_health"))
    args = ap.parse_args()

    ctx = demo_context()
    items = generate_recommendations(ctx, student_id=args.student_id, prediction_id=args.prediction_id)

    inserted: list[int] | None = None
    if not args.dry_run:
        inserted = save_recommendations_to_db(
            items,
            host=args.mysql_host,
            port=args.mysql_port,
            user=args.mysql_user,
            password=args.mysql_password,
            database=args.mysql_db,
        )
        print("[DB] 已插入 recommendation_results 行数:", len(inserted), "ids:", inserted)

    payload = items_to_json_dict(items, inserted)
    text = json.dumps(payload, ensure_ascii=False, indent=2)
    print(text)

    if args.out_json:
        out_path = Path(args.out_json)
        out_path.parent.mkdir(parents=True, exist_ok=True)
        out_path.write_text(text, encoding="utf-8")
        print("[文件] 已写入", out_path)


if __name__ == "__main__":
    main()
