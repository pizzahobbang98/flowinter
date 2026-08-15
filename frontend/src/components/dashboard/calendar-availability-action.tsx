"use client";

import {
  CalendarAvailabilityRequestError,
  getCalendarAvailability,
} from "@/lib/calendar-availability";
import type {
  CalendarAvailabilityResponse,
  CalendarAvailabilitySlot,
} from "@/types/calendar-availability";
import { useState } from "react";

type CalendarAvailabilityState = "idle" | "loading" | "success" | "error";
const MAX_SELECTED_INTERVIEW_TIMES = 3;

export function CalendarAvailabilityAction({
  applicationCode,
  candidateName,
  candidateEmail,
  interviewerAssigned,
  jobTitle,
}: {
  applicationCode: string;
  candidateName: string;
  candidateEmail: string;
  interviewerAssigned: boolean;
  jobTitle: string;
}) {
  const [searchStart, setSearchStart] = useState("");
  const [searchEnd, setSearchEnd] = useState("");
  const [state, setState] = useState<CalendarAvailabilityState>("idle");
  const [result, setResult] = useState<CalendarAvailabilityResponse | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [selectedSlots, setSelectedSlots] = useState<Set<string>>(() => new Set());
  const hasValidRange = searchStart !== "" && searchEnd !== "" && searchStart < searchEnd;
  const canSearchAvailability = interviewerAssigned && hasValidRange && state !== "loading";
  const selectedInterviewTimes = result?.availableSlots.filter((slot) => selectedSlots.has(slot.start)) ?? [];
  const canCreateEmailDraft = selectedInterviewTimes.length > 0
    && selectedInterviewTimes.length <= MAX_SELECTED_INTERVIEW_TIMES
    && candidateEmail.trim() !== "";

  async function handleAvailabilityLookup() {
    if (!canSearchAvailability) {
      return;
    }

    setState("loading");
    setResult(null);
    setError(null);
    setSelectedSlots(new Set());

    try {
      const availability = await getCalendarAvailability(applicationCode, {
        searchStart: toSeoulOffsetDateTime(searchStart),
        searchEnd: toSeoulOffsetDateTime(searchEnd),
      });
      setResult(availability);
      setState("success");
    } catch (requestError) {
      setError(getUserErrorMessage(requestError));
      setState("error");
    }
  }

  function toggleSelectedSlot(slot: CalendarAvailabilitySlot) {
    setSelectedSlots((currentSelectedSlots) => {
      const nextSelectedSlots = new Set(currentSelectedSlots);

      if (nextSelectedSlots.has(slot.start)) {
        nextSelectedSlots.delete(slot.start);
      } else if (nextSelectedSlots.size < MAX_SELECTED_INTERVIEW_TIMES) {
        nextSelectedSlots.add(slot.start);
      }

      return nextSelectedSlots;
    });
  }

  function handleEmailDraftCreation() {
    if (!canCreateEmailDraft) {
      return;
    }

    const subject = `[Flowinter] ${jobTitle} 면접 일정 조율 안내`;
    const body = createInterviewScheduleEmailBody(candidateName, jobTitle, selectedInterviewTimes);
    const composeUrl = "https://mail.google.com/mail/?view=cm&fs=1"
      + `&to=${encodeURIComponent(candidateEmail)}`
      + `&su=${encodeURIComponent(subject)}`
      + `&body=${encodeURIComponent(body)}`;

    window.open(composeUrl, "_blank", "noopener,noreferrer");
  }

  return (
    <section className="mt-7 rounded-xl border border-slate-200 bg-slate-50 p-5" aria-labelledby="calendar-availability-title">
      <h3 className="font-semibold text-slate-950" id="calendar-availability-title">면접 일정 조율</h3>
      <p className="mt-2 text-sm leading-6 text-slate-700">
        확정된 면접관들의 공통 가능한 시간을 확인합니다.
      </p>

      {!interviewerAssigned && (
        <p className="mt-3 text-sm leading-6 text-amber-800">
          면접관이 확정되면 가능한 면접 시간을 조회할 수 있습니다.
        </p>
      )}

      <section className="mt-5 border-t border-slate-200 pt-5" aria-labelledby="availability-search-period-title">
        <h4 className="text-sm font-semibold text-slate-950" id="availability-search-period-title">1. 조회 기간 선택</h4>
        <div className="mt-4 grid gap-4 sm:grid-cols-2">
          <div>
            <label className="block text-sm font-semibold text-slate-800" htmlFor="calendar-availability-search-start">
              조회 시작일
            </label>
            <input
              className="mt-2 w-full rounded-lg border border-slate-300 bg-white px-3 py-2.5 text-sm text-slate-900 shadow-sm outline-none transition placeholder:text-slate-400 focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100"
              id="calendar-availability-search-start"
              onChange={(event) => setSearchStart(event.target.value)}
              type="datetime-local"
              value={searchStart}
            />
          </div>
          <div>
            <label className="block text-sm font-semibold text-slate-800" htmlFor="calendar-availability-search-end">
              조회 종료일
            </label>
            <input
              className="mt-2 w-full rounded-lg border border-slate-300 bg-white px-3 py-2.5 text-sm text-slate-900 shadow-sm outline-none transition placeholder:text-slate-400 focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100"
              id="calendar-availability-search-end"
              onChange={(event) => setSearchEnd(event.target.value)}
              type="datetime-local"
              value={searchEnd}
            />
          </div>
        </div>

        {searchStart !== "" && searchEnd !== "" && !hasValidRange && (
          <p className="mt-3 text-sm text-rose-700">조회 시작일은 조회 종료일보다 빨라야 합니다.</p>
        )}

        <button
          className="mt-5 rounded-lg bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:bg-indigo-300"
          disabled={!canSearchAvailability}
          onClick={handleAvailabilityLookup}
          type="button"
        >
          가능 시간 조회
        </button>
      </section>

      <div aria-live="polite" className="mt-3 text-sm leading-6">
        {state === "loading" && (
          <p className="text-slate-700">가능 시간을 조회하고 있습니다.</p>
        )}
        {state === "error" && error !== null && (
          <p className="text-rose-700">{error}</p>
        )}
      </div>

      {state === "success" && result !== null && (
        <section className="mt-6 border-t border-slate-200 pt-5" aria-labelledby="available-slots-title">
          <h4 className="text-sm font-semibold text-slate-950" id="available-slots-title">2. 가능한 면접 시간</h4>
          {result.availableSlots.length === 0 ? (
            <p className="mt-3 text-sm leading-6 text-slate-700">검색 기간에 가능한 공통 시간이 없습니다.</p>
          ) : (
            <>
              <p className="mt-2 text-sm leading-6 text-slate-700">
                지원자에게 안내할 면접 후보 시간을 최대 3개까지 선택해 주세요.
              </p>
              <p className="mt-3 text-sm font-semibold text-slate-800">
                선택한 시간 {selectedSlots.size} / {MAX_SELECTED_INTERVIEW_TIMES}
              </p>
              <ul className="mt-3 max-h-72 space-y-2 overflow-y-auto pr-1">
                {result.availableSlots.map((slot) => {
                  const isSelected = selectedSlots.has(slot.start);
                  const isDisabled = !isSelected && selectedSlots.size === MAX_SELECTED_INTERVIEW_TIMES;

                  return (
                    <li className={`rounded-lg border ${isSelected ? "border-indigo-200 bg-indigo-50/60" : "border-slate-200 bg-white"}`} key={`${slot.start}-${slot.end}`}>
                      <label className={`flex cursor-pointer items-center gap-3 px-4 py-3 text-sm text-slate-800 ${isDisabled ? "cursor-not-allowed opacity-50" : ""}`}>
                        <input
                          checked={isSelected}
                          className="h-4 w-4 rounded border-slate-300 text-indigo-600 focus:ring-indigo-500"
                          disabled={isDisabled}
                          onChange={() => toggleSelectedSlot(slot)}
                          type="checkbox"
                        />
                        <span>{formatCalendarAvailabilitySlot(slot)}</span>
                      </label>
                    </li>
                  );
                })}
              </ul>
              <section className="mt-5 border-t border-slate-200 pt-5" aria-labelledby="candidate-guidance-title">
                <h4 className="text-sm font-semibold text-slate-950" id="candidate-guidance-title">3. 지원자 안내</h4>
                <p className="text-sm leading-6 text-slate-700">
                  선택한 시간을 바탕으로 지원자에게 보낼 안내 메일을 준비합니다.
                </p>
                <button
                  className="mt-3 rounded-lg bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:bg-indigo-300"
                  disabled={!canCreateEmailDraft}
                  onClick={handleEmailDraftCreation}
                  type="button"
                >
                  지원자 안내 메일 초안 만들기
                </button>
              </section>
            </>
          )}
        </section>
      )}
    </section>
  );
}

function toSeoulOffsetDateTime(value: string): string {
  return `${value}${value.length === 16 ? ":00" : ""}+09:00`;
}

function getUserErrorMessage(error: unknown): string {
  if (error instanceof CalendarAvailabilityRequestError) {
    switch (error.errorCode) {
      case "INTERVIEWER_NOT_ASSIGNED":
        return "확정된 면접관이 없습니다.";
      case "CALENDAR_NOT_CONFIGURED":
        return "확정 면접관의 캘린더 설정을 확인해 주세요.";
      case "INVALID_APPLICATION_STAGE":
        return "현재 단계에서는 면접 가능 시간을 조회할 수 없습니다.";
      case "CALENDAR_AVAILABILITY_UNAVAILABLE":
        return "면접 가능 시간 조회에 실패했습니다. 잠시 후 다시 시도해 주세요.";
      default:
        return error.message;
    }
  }

  return "면접 가능 시간 조회에 실패했습니다. 잠시 후 다시 시도해 주세요.";
}

function formatCalendarAvailabilitySlot(slot: CalendarAvailabilitySlot): string {
  const start = splitCalendarDateTime(slot.start);
  const end = splitCalendarDateTime(slot.end);

  return start.date === end.date
    ? `${start.date} ${start.time} ~ ${end.time}`
    : `${start.date} ${start.time} ~ ${end.date} ${end.time}`;
}

function splitCalendarDateTime(value: string): { date: string; time: string } {
  const separatorIndex = value.indexOf("T");
  if (separatorIndex === -1) {
    return { date: value, time: "" };
  }

  return {
    date: value.slice(0, separatorIndex).replaceAll("-", ". "),
    time: value.slice(separatorIndex + 1, separatorIndex + 6),
  };
}

function createInterviewScheduleEmailBody(
  candidateName: string,
  jobTitle: string,
  selectedInterviewTimes: CalendarAvailabilitySlot[],
): string {
  const interviewTimes = selectedInterviewTimes
    .map((slot, index) => `${index + 1}. ${formatInterviewCandidateTime(slot)}`)
    .join("\n");

  return `${candidateName}님, 안녕하세요.

${jobTitle} 채용 면접 일정을 조율하고자 합니다.
아래 일정 중 참석 가능한 시간을 확인해 주세요.

${interviewTimes}

가능한 시간을 회신해 주시면 확인 후 면접 일정을 안내드리겠습니다.

감사합니다.`;
}

function formatInterviewCandidateTime(slot: CalendarAvailabilitySlot): string {
  const start = splitCalendarDateTime(slot.start);
  const end = splitCalendarDateTime(slot.end);
  const startDate = formatKoreanDate(slot.start);
  const endDate = formatKoreanDate(slot.end);

  return startDate === endDate
    ? `${startDate} ${start.time} ~ ${end.time}`
    : `${startDate} ${start.time} ~ ${endDate} ${end.time}`;
}

function formatKoreanDate(value: string): string {
  const date = value.slice(0, value.indexOf("T"));
  const [year, month, day] = date.split("-");

  return `${year}년 ${Number(month)}월 ${Number(day)}일`;
}
