"""Flowinter Agentria plugin registration."""

from . import schemas, tools


def register(ctx):
    ctx.register_tool(
        name="analyze_recruitment_risk",
        toolset="flowinter-agentria",
        schema=schemas.ANALYZE_RECRUITMENT_RISK,
        handler=tools.analyze_recruitment_risk,
    )
