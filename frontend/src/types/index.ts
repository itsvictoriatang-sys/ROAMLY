export interface User {
  id: number;
  email: string;
  displayName: string;
  createdAt: string;
}

export interface RegisterRequest {
  email: string;
  password: string;
  displayName: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface LoginResponse {
  token: string;
  user: User;
}

export type TripRole = "OWNER" | "EDITOR" | "VIEWER";

export interface Trip {
  id: number;
  name: string;
  destination: string;
  startDate: string;
  endDate: string;
  createdAt: string;
  updatedAt: string;
}

export interface CreateTripRequest {
  name: string;
  destination: string;
  startDate: string;
  endDate: string;
}

export interface TripMember {
  id: number;
  tripId: number;
  userId: number;
  email: string;
  displayName: string;
  role: TripRole;
  joinedAt: string;
}

export interface AddMemberRequest {
  email: string;
  role: "EDITOR" | "VIEWER";
}

export type ItineraryItemType =
  | "ACTIVITY"
  | "FOOD"
  | "TRANSPORTATION"
  | "ACCOMMODATION"
  | "OTHER";

export interface ItineraryItem {
  id: number;
  tripId: number;
  title: string;
  location: string | null;
  type: ItineraryItemType;
  startTime: string;
  endTime: string;
  notes: string | null;
  createdAt: string;
  updatedAt: string;
  version: number;
}

export interface CreateItineraryItemRequest {
  title: string;
  location?: string;
  type: ItineraryItemType;
  startTime: string;
  endTime: string;
  notes?: string;
}

export interface UpdateItineraryItemRequest extends CreateItineraryItemRequest {
  version: number;
}

export type ItineraryEventType = "CREATED" | "UPDATED" | "DELETED";

export interface ItineraryEvent {
  eventType: ItineraryEventType;
  tripId: number;
  itemId: number;
  performedBy: string;
  item: ItineraryItem | null;
  timestamp: string;
}
