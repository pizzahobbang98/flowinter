export type InterviewerCandidate = {
  id: string;
  name: string;
  email: string;
  roleTitle: string;
};

export type InterviewerCandidatesResponse = {
  team: {
    name: string;
  };
  interviewers: InterviewerCandidate[];
};
