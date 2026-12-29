import apiClient from "./client";

import type {
  ItineraryItem,
  CreateItineraryItemRequest,
  UpdateItineraryItemRequest,
} from "../types";

export const itineraryApi = {
  async getItems(tripId: number): Promise<ItineraryItem[]> {
    const response = await apiClient.get<ItineraryItem[]>(
      `/trips/${tripId}/itinerary`,
    );

    return response.data;
  },

  async createItem(
    tripId: number,
    request: CreateItineraryItemRequest,
  ): Promise<ItineraryItem> {
    const response = await apiClient.post<ItineraryItem>(
      `/trips/${tripId}/itinerary`,
      request,
    );

    return response.data;
  },

  async updateItem(
    tripId: number,
    itemId: number,
    request: UpdateItineraryItemRequest,
  ): Promise<ItineraryItem> {
    const response = await apiClient.put<ItineraryItem>(
      `/trips/${tripId}/itinerary/${itemId}`,
      request,
    );

    return response.data;
  },

  async deleteItem(tripId: number, itemId: number): Promise<void> {
    await apiClient.delete(`/trips/${tripId}/itinerary/${itemId}`);
  },
};
