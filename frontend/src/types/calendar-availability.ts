export type CalendarAvailabilityRequest = {
  searchStart: string;
  searchEnd: string;
};

export type CalendarAvailabilitySlot = {
  start: string;
  end: string;
};

export type CalendarAvailabilityResponse = {
  status: string;
  timezone: string;
  durationMinutes: number;
  availableSlots: CalendarAvailabilitySlot[];
};
