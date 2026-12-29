import { useCallback, useEffect, useRef, useState } from "react";

import {
  Alert,
  Button,
  Card,
  Empty,
  Popconfirm,
  Space,
  Spin,
  Tabs,
  Tag,
  Typography,
  message,
} from "antd";

import {
  ArrowLeftOutlined,
  CalendarOutlined,
  ClockCircleOutlined,
  DeleteOutlined,
  EditOutlined,
  EnvironmentOutlined,
  PlusOutlined,
  TeamOutlined,
  ReloadOutlined,
} from "@ant-design/icons";

import { useNavigate, useParams } from "react-router-dom";

import dayjs from "dayjs";

import { tripApi } from "../api/trip";
import { itineraryApi } from "../api/itinerary";
import { useAuth } from "../context/AuthContext";
import { getErrorMessage } from "../utils/error";

import ItineraryForm from "../components/ItineraryForm";
import MemberManagement from "../components/MemberManagement";

import { useItinerarySocket } from "../hooks/useItinerarySocket";

import type {
  Trip,
  TripMember,
  ItineraryItem,
  ItineraryEvent,
  ItineraryItemType,
} from "../types";

const { Title, Text, Paragraph } = Typography;

const typeColors: Record<ItineraryItemType, string> = {
  ACTIVITY: "blue",
  FOOD: "orange",
  TRANSPORTATION: "purple",
  ACCOMMODATION: "cyan",
  OTHER: "default",
};

function sortItems(items: ItineraryItem[]) {
  return [...items].sort(
    (a, b) => dayjs(a.startTime).valueOf() - dayjs(b.startTime).valueOf(),
  );
}

function upsertItem(items: ItineraryItem[], incoming: ItineraryItem) {
  const existing = items.find((item) => item.id === incoming.id);

  if (existing && existing.version > incoming.version) {
    return items;
  }

  return sortItems([
    ...items.filter((item) => item.id !== incoming.id),
    incoming,
  ]);
}

export default function TripDetailPage() {
  const { tripId: tripIdParam } = useParams();
  const tripId = Number(tripIdParam);

  const navigate = useNavigate();
  const { user } = useAuth();

  const [trip, setTrip] = useState<Trip | null>(null);
  const [members, setMembers] = useState<TripMember[]>([]);
  const [items, setItems] = useState<ItineraryItem[]>([]);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const [formOpen, setFormOpen] = useState(false);

  const [editingItem, setEditingItem] = useState<ItineraryItem | null>(null);

  const [deletingId, setDeletingId] = useState<number | null>(null);

  const [messageApi, contextHolder] = message.useMessage();

  const revisionRef = useRef(0);

  const currentRole =
    members.find(
      (member) => member.userId === user?.id || member.email === user?.email,
    )?.role ?? null;

  const canEdit = currentRole === "OWNER" || currentRole === "EDITOR";

  const loadItems = useCallback(async () => {
    const revision = ++revisionRef.current;

    const data = await itineraryApi.getItems(tripId);

    if (revision === revisionRef.current) {
      setItems(sortItems(data));
    }
  }, [tripId]);

  const loadMembers = useCallback(async () => {
    const data = await tripApi.getTripMembers(tripId);
    setMembers(data);
  }, [tripId]);

  const loadTrip = useCallback(async () => {
    setLoading(true);
    setError("");

    try {
      if (!Number.isSafeInteger(tripId) || tripId <= 0) {
        throw new Error("Invalid trip ID.");
      }

      const trips = await tripApi.getTrips();

      const selectedTrip = trips.find((item) => item.id === tripId);

      if (!selectedTrip) {
        throw new Error("Trip not found or access denied.");
      }

      setTrip(selectedTrip);

      await Promise.all([loadMembers(), loadItems()]);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [tripId, loadMembers, loadItems]);

  useEffect(() => {
    void loadTrip();
  }, [loadTrip]);

  function handleSocketEvent(event: ItineraryEvent) {
    revisionRef.current++;

    if (event.eventType === "DELETED") {
      setItems((previous) =>
        previous.filter((item) => item.id !== event.itemId),
      );
    } else if (event.item) {
      const incoming = event.item;

      setItems((previous) => upsertItem(previous, incoming));
    }

    if (event.performedBy !== user?.email) {
      messageApi.info("The itinerary was updated by a trip member.");
    }

    void loadItems().catch(() => {
      // Keep the event-based update if refresh fails.
    });
  }

  const socketStatus = useItinerarySocket(
    trip?.id === tripId && currentRole ? tripId : 0,
    handleSocketEvent,
    () => {
      void loadItems().catch(() => {
        // The user can refresh manually.
      });
    },
  );

  function openCreateForm() {
    setEditingItem(null);
    setFormOpen(true);
  }

  function openEditForm(item: ItineraryItem) {
    setEditingItem(item);
    setFormOpen(true);
  }

  function closeForm() {
    setFormOpen(false);
    setEditingItem(null);
  }

  function handleSaved(item: ItineraryItem) {
    revisionRef.current++;

    setItems((previous) => upsertItem(previous, item));

    messageApi.success(
      editingItem
        ? "Itinerary updated successfully."
        : "Itinerary item added successfully.",
    );

    void loadItems().catch(() => {
      // Keep the successful local update.
    });
  }

  async function handleDelete(itemId: number) {
    setDeletingId(itemId);

    try {
      await itineraryApi.deleteItem(tripId, itemId);

      revisionRef.current++;

      setItems((previous) => previous.filter((item) => item.id !== itemId));

      messageApi.success("Itinerary item deleted.");

      void loadItems().catch(() => {
        // Keep the successful local deletion.
      });
    } catch (err) {
      messageApi.error(getErrorMessage(err));
    } finally {
      setDeletingId(null);
    }
  }

  async function handleRefresh() {
    try {
      await Promise.all([loadItems(), loadMembers()]);

      messageApi.success("Trip refreshed.");
    } catch (err) {
      messageApi.error(getErrorMessage(err));
    }
  }

  if (loading) {
    return (
      <div className="page-loading">
        <Spin size="large" />
      </div>
    );
  }

  if (error || !trip) {
    return (
      <div>
        <Button
          icon={<ArrowLeftOutlined />}
          onClick={() => navigate("/trips")}
          style={{ marginBottom: 24 }}
        >
          Back to trips
        </Button>

        <Alert type="error" showIcon message={error || "Trip not found."} />
      </div>
    );
  }

  const groupedItems = items.reduce<Record<string, ItineraryItem[]>>(
    (groups, item) => {
      const date = dayjs(item.startTime).format("YYYY-MM-DD");

      if (!groups[date]) {
        groups[date] = [];
      }

      groups[date].push(item);

      return groups;
    },
    {},
  );

  return (
    <div className="trip-detail-page">
      {contextHolder}

      <Button
        type="text"
        icon={<ArrowLeftOutlined />}
        onClick={() => navigate("/trips")}
        style={{ marginBottom: 20 }}
      >
        Back to My Trips
      </Button>

      <div className="trip-detail-hero">
        <div>
          <Space wrap>
            {currentRole && <Tag color="blue">{currentRole}</Tag>}

            <Tag color={socketStatus === "connected" ? "green" : "default"}>
              {socketStatus === "connected"
                ? "Live collaboration"
                : socketStatus === "connecting"
                  ? "Connecting..."
                  : "Offline"}
            </Tag>
          </Space>

          <Title level={1}>{trip.name}</Title>

          <Space wrap size="large">
            <Text>
              <EnvironmentOutlined /> {trip.destination}
            </Text>

            <Text>
              <CalendarOutlined /> {trip.startDate} — {trip.endDate}
            </Text>

            <Text>
              <TeamOutlined /> {members.length} members
            </Text>
          </Space>
        </div>

        <Button icon={<ReloadOutlined />} onClick={handleRefresh}>
          Refresh
        </Button>
      </div>

      <Tabs
        defaultActiveKey="itinerary"
        items={[
          {
            key: "itinerary",
            label: `Itinerary (${items.length})`,
            children: (
              <div className="itinerary-section">
                <div className="section-heading">
                  <div>
                    <Title level={3}>Your itinerary</Title>

                    <Text type="secondary">
                      Organize your activities day by day.
                    </Text>
                  </div>

                  {canEdit && (
                    <Button
                      type="primary"
                      icon={<PlusOutlined />}
                      onClick={openCreateForm}
                    >
                      Add activity
                    </Button>
                  )}
                </div>

                {items.length === 0 ? (
                  <Card>
                    <Empty description="No itinerary items yet">
                      {canEdit && (
                        <Button type="primary" onClick={openCreateForm}>
                          Add your first activity
                        </Button>
                      )}
                    </Empty>
                  </Card>
                ) : (
                  Object.entries(groupedItems).map(([date, dayItems]) => (
                    <div key={date} className="itinerary-day">
                      <Title level={4}>
                        {dayjs(date).format("dddd, MMMM D")}
                      </Title>

                      <div className="itinerary-timeline">
                        {dayItems.map((item) => (
                          <Card key={item.id} className="itinerary-card">
                            <div className="itinerary-card-content">
                              <div className="itinerary-time">
                                <ClockCircleOutlined />

                                <Text strong>
                                  {dayjs(item.startTime).format("HH:mm")}
                                </Text>

                                <Text type="secondary">
                                  {dayjs(item.endTime).format(
                                    dayjs(item.endTime).isSame(
                                      dayjs(item.startTime),
                                      "day",
                                    )
                                      ? "HH:mm"
                                      : "MMM D, HH:mm",
                                  )}
                                </Text>
                              </div>

                              <div className="itinerary-info">
                                <Tag color={typeColors[item.type]}>
                                  {item.type}
                                </Tag>

                                <Title level={4}>{item.title}</Title>

                                {item.location && (
                                  <Text type="secondary">
                                    <EnvironmentOutlined /> {item.location}
                                  </Text>
                                )}

                                {item.notes && (
                                  <Paragraph className="itinerary-notes">
                                    {item.notes}
                                  </Paragraph>
                                )}
                              </div>

                              {canEdit && (
                                <Space>
                                  <Button
                                    aria-label="Edit activity"
                                    icon={<EditOutlined />}
                                    onClick={() => openEditForm(item)}
                                  />

                                  <Popconfirm
                                    title="Delete this activity?"
                                    description="This action cannot be undone."
                                    onConfirm={() => handleDelete(item.id)}
                                    okText="Delete"
                                    cancelText="Cancel"
                                  >
                                    <Button
                                      danger
                                      aria-label="Delete activity"
                                      icon={<DeleteOutlined />}
                                      loading={deletingId === item.id}
                                    />
                                  </Popconfirm>
                                </Space>
                              )}
                            </div>
                          </Card>
                        ))}
                      </div>
                    </div>
                  ))
                )}
              </div>
            ),
          },
          {
            key: "members",
            label: `Members (${members.length})`,
            children: (
              <MemberManagement
                tripId={tripId}
                members={members}
                currentRole={currentRole}
                onMembersChanged={loadMembers}
              />
            ),
          },
        ]}
      />

      <ItineraryForm
        open={formOpen}
        tripId={tripId}
        tripStartDate={trip.startDate}
        tripEndDate={trip.endDate}
        editingItem={editingItem}
        onClose={closeForm}
        onSaved={handleSaved}
      />
    </div>
  );
}
