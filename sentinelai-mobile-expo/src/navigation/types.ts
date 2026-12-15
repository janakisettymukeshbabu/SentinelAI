import { NavigatorScreenParams } from '@react-navigation/native';

export type EmployeeIssuesStackParamList = {
  MyIssuesList: undefined;
  IssueDetails: { incidentId: string };
  ReportIncident: undefined;
};

export type EmployeeTabParamList = {
  Dashboard: undefined;
  'My Issues': NavigatorScreenParams<EmployeeIssuesStackParamList>;
  Notifications: undefined;
  Profile: undefined;
};

export type SolverIssueStackParamList = {
  AssignedIssuesList: undefined;
  IssueDetails: { incidentId: string };
  IocInvestigation: { incidentId: string; initialUrl?: string };
  RemediationTaskDetails?: { taskId: string };
  Notifications: undefined;
};

export type SolverTabParamList = {
  Dashboard: undefined;
  'Assigned Issues': NavigatorScreenParams<SolverIssueStackParamList>;
  Profile: undefined;
};
