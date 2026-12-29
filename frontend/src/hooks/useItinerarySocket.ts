import { useEffect, useRef, useState } from "react";
import { Client } from "@stomp/stompjs";

import { TOKEN_KEY } from "../api/client";
import type { ItineraryEvent } from "../types";

export type SocketStatus =
  | "connecting"
  | "connected"
  | "disconnected"
  | "error";

export function useItinerarySocket(
  tripId: number,
  onEvent: (event: ItineraryEvent) => void,
  onConnected: () => void,
) {
  const [status, setStatus] = useState<SocketStatus>("disconnected");

  const eventRef = useRef(onEvent);
  const connectedRef = useRef(onConnected);

  useEffect(() => {
    eventRef.current = onEvent;
    connectedRef.current = onConnected;
  }, [onEvent, onConnected]);

  useEffect(() => {
    const token = localStorage.getItem(TOKEN_KEY);

    if (!token || !Number.isSafeInteger(tripId) || tripId <= 0) {
      return;
    }

    let active = true;

    const client = new Client({
      brokerURL: import.meta.env.VITE_WS_URL || "ws://localhost:8080/ws",

      reconnectDelay: 5000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      connectionTimeout: 10000,
    });

    client.beforeConnect = () => {
      const currentToken = localStorage.getItem(TOKEN_KEY);

      client.connectHeaders = {
        Authorization: `Bearer ${currentToken ?? ""}`,
      };

      if (active) {
        setStatus("connecting");
      }
    };

    client.onConnect = () => {
      if (!active) return;

      client.subscribe(`/topic/trips/${tripId}/itinerary`, (message) => {
        if (!active) return;

        try {
          const event = JSON.parse(message.body) as ItineraryEvent;

          if (event.tripId === tripId) {
            eventRef.current(event);
          }
        } catch (error) {
          console.error("Invalid itinerary event", error);
        }
      });

      setStatus("connected");
      connectedRef.current();
    };

    client.onStompError = () => {
      if (active) {
        setStatus("error");
      }

      void client.deactivate();
    };

    client.onWebSocketError = () => {
      if (active) {
        setStatus("error");
      }
    };

    client.onWebSocketClose = () => {
      if (active) {
        setStatus("disconnected");
      }
    };

    client.activate();

    return () => {
      active = false;
      void client.deactivate();
    };
  }, [tripId]);

  return status;
}
