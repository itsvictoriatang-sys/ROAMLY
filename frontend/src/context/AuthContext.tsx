import { createContext, useContext, useEffect, useState } from "react";

import type { ReactNode } from "react";

import { authApi } from "../api/auth";
import { TOKEN_KEY } from "../api/client";

import type { User, LoginRequest, RegisterRequest } from "../types";

interface AuthContextType {
  user: User | null;
  loading: boolean;
  isAuthenticated: boolean;
  login: (request: LoginRequest) => Promise<void>;
  register: (request: RegisterRequest) => Promise<void>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;

    async function initializeAuth() {
      const token = localStorage.getItem(TOKEN_KEY);

      if (!token) {
        if (active) setLoading(false);
        return;
      }

      try {
        const currentUser = await authApi.getCurrentUser();

        if (active) {
          setUser(currentUser);
        }
      } catch {
        if (active) {
          localStorage.removeItem(TOKEN_KEY);
          setUser(null);
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    }

    function handleUnauthorized() {
      setUser(null);
    }

    window.addEventListener("roamly:unauthorized", handleUnauthorized);

    void initializeAuth();

    return () => {
      active = false;

      window.removeEventListener("roamly:unauthorized", handleUnauthorized);
    };
  }, []);

  async function login(request: LoginRequest) {
    const response = await authApi.login(request);

    localStorage.setItem(TOKEN_KEY, response.token);

    setUser(response.user);
  }

  async function register(request: RegisterRequest) {
    await authApi.register(request);

    await login({
      email: request.email,
      password: request.password,
    });
  }

  function logout() {
    localStorage.removeItem(TOKEN_KEY);
    setUser(null);
  }

  return (
    <AuthContext.Provider
      value={{
        user,
        loading,
        isAuthenticated: user !== null,
        login,
        register,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);

  if (!context) {
    throw new Error("useAuth must be used within an AuthProvider");
  }

  return context;
}
