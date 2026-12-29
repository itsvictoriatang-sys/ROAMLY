import apiClient from "./client";

import type {
  Trip,
  TripMember,
  CreateTripRequest,
  AddMemberRequest,
} from "../types";

export const tripApi = {
  async getTrips(): Promise<Trip[]> {
    const response = await apiClient.get<Trip[]>("/trips");

    return response.data;
  },

  async createTrip(request: CreateTripRequest): Promise<Trip> {
    const response = await apiClient.post<Trip>("/trips", request);

    return response.data;
  },

  async getTripMembers(tripId: number): Promise<TripMember[]> {
    const response = await apiClient.get<TripMember[]>(
      `/trips/${tripId}/members`,
    );

    return response.data;
  },

  async addMember(
    tripId: number,
    request: AddMemberRequest,
  ): Promise<TripMember> {
    const response = await apiClient.post<TripMember>(
      `/trips/${tripId}/members`,
      request,
    );

    return response.data;
  },
};
