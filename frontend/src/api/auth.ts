import apiClient from "./client";

import type {
  User,
  RegisterRequest,
  LoginRequest,
  LoginResponse,
} from "../types";

export const authApi = {
  async register(request: RegisterRequest): Promise<User> {
    const response = await apiClient.post<User>("/users/register", request);

    return response.data;
  },

  async login(request: LoginRequest): Promise<LoginResponse> {
    const response = await apiClient.post<LoginResponse>(
      "/auth/login",
      request,
    );

    return response.data;
  },

  async getCurrentUser(): Promise<User> {
    const response = await apiClient.get<User>("/users/me");

    return response.data;
  },
};
