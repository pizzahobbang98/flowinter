export function formatElapsedStageTime(hoursInCurrentStage: number): string {
  const elapsedHours = Math.max(0, Math.floor(hoursInCurrentStage));

  if (elapsedHours === 0) {
    return "오늘 시작";
  }

  if (elapsedHours < 24) {
    return "1일 미만 경과";
  }

  return `${Math.floor(elapsedHours / 24)}일 경과`;
}
