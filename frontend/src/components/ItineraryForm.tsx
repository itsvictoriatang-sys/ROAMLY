import { useEffect, useState } from "react";

import { Alert, DatePicker, Form, Input, Modal, Select } from "antd";

import dayjs from "dayjs";
import type { Dayjs } from "dayjs";

import { itineraryApi } from "../api/itinerary";
import { getErrorMessage } from "../utils/error";

import type {
  ItineraryItem,
  ItineraryItemType,
  CreateItineraryItemRequest,
} from "../types";

interface ItineraryFormProps {
  open: boolean;
  tripId: number;
  tripStartDate: string;
  tripEndDate: string;
  editingItem: ItineraryItem | null;
  onClose: () => void;
  onSaved: (item: ItineraryItem) => void;
}

interface ItineraryFormValues {
  title: string;
  location?: string;
  type: ItineraryItemType;
  startTime: Dayjs;
  endTime: Dayjs;
  notes?: string;
}

const itemTypeOptions = [
  { value: "ACTIVITY", label: "Activity" },
  { value: "FOOD", label: "Food & Dining" },
  { value: "TRANSPORTATION", label: "Transportation" },
  { value: "ACCOMMODATION", label: "Accommodation" },
  { value: "OTHER", label: "Other" },
];

export default function ItineraryForm({
  open,
  tripId,
  tripStartDate,
  tripEndDate,
  editingItem,
  onClose,
  onSaved,
}: ItineraryFormProps) {
  const [form] = Form.useForm<ItineraryFormValues>();

  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");

  const isEditing = editingItem !== null;

  useEffect(() => {
    if (!open) {
      return;
    }

    form.resetFields();
    setError("");

    if (editingItem) {
      form.setFieldsValue({
        title: editingItem.title,
        location: editingItem.location ?? "",
        type: editingItem.type,
        startTime: dayjs(editingItem.startTime),
        endTime: dayjs(editingItem.endTime),
        notes: editingItem.notes ?? "",
      });
    } else {
      form.setFieldsValue({
        type: "ACTIVITY",
      });
    }
  }, [open, editingItem, form]);

  function disabledDate(current: Dayjs) {
    return (
      current.isBefore(dayjs(tripStartDate), "day") ||
      current.isAfter(dayjs(tripEndDate), "day")
    );
  }

  async function handleSubmit(values: ItineraryFormValues) {
    setSubmitting(true);
    setError("");

    try {
      const request: CreateItineraryItemRequest = {
        title: values.title.trim(),
        location: values.location?.trim() || "",
        type: values.type,
        startTime: values.startTime.format("YYYY-MM-DDTHH:mm:ss"),
        endTime: values.endTime.format("YYYY-MM-DDTHH:mm:ss"),
        notes: values.notes?.trim() || "",
      };

      let savedItem: ItineraryItem;

      if (editingItem) {
        savedItem = await itineraryApi.updateItem(tripId, editingItem.id, {
          ...request,
          version: editingItem.version,
        });
      } else {
        savedItem = await itineraryApi.createItem(tripId, request);
      }

      onSaved(savedItem);
      form.resetFields();
      onClose();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <Modal
      title={isEditing ? "Edit itinerary item" : "Add itinerary item"}
      open={open}
      onCancel={onClose}
      onOk={() => form.submit()}
      okText={isEditing ? "Save changes" : "Add item"}
      confirmLoading={submitting}
      maskClosable={!submitting}
      cancelButtonProps={{ disabled: submitting }}
      closable={!submitting}
      width={600}
    >
      {error && (
        <Alert
          type="error"
          message={error}
          showIcon
          style={{ marginTop: 16, marginBottom: 16 }}
        />
      )}

      <Form<ItineraryFormValues>
        form={form}
        layout="vertical"
        onFinish={handleSubmit}
        style={{ marginTop: 24 }}
      >
        <Form.Item
          name="title"
          label="Title"
          rules={[
            {
              required: true,
              whitespace: true,
              message: "Please enter a title.",
            },
            {
              max: 150,
              message: "Title is too long.",
            },
          ]}
        >
          <Input placeholder="Visit the Space Needle" />
        </Form.Item>

        <Form.Item name="location" label="Location" rules={[{ max: 255 }]}>
          <Input placeholder="400 Broad St, Seattle" />
        </Form.Item>

        <Form.Item name="type" label="Category" rules={[{ required: true }]}>
          <Select options={itemTypeOptions} />
        </Form.Item>

        <Form.Item
          name="startTime"
          label="Start time"
          rules={[
            {
              required: true,
              message: "Please select a start time.",
            },
          ]}
        >
          <DatePicker
            showTime
            disabledDate={disabledDate}
            format="YYYY-MM-DD HH:mm"
            style={{ width: "100%" }}
          />
        </Form.Item>

        <Form.Item
          name="endTime"
          label="End time"
          dependencies={["startTime"]}
          rules={[
            {
              required: true,
              message: "Please select an end time.",
            },
            ({ getFieldValue }) => ({
              validator(_, value: Dayjs | undefined) {
                const startTime = getFieldValue("startTime") as
                  | Dayjs
                  | undefined;

                if (!value || !startTime || value.isAfter(startTime)) {
                  return Promise.resolve();
                }

                return Promise.reject(
                  new Error("End time must be after start time."),
                );
              },
            }),
          ]}
        >
          <DatePicker
            showTime
            disabledDate={disabledDate}
            format="YYYY-MM-DD HH:mm"
            style={{ width: "100%" }}
          />
        </Form.Item>

        <Form.Item name="notes" label="Notes" rules={[{ max: 1000 }]}>
          <Input.TextArea
            rows={4}
            maxLength={1000}
            showCount
            placeholder="Tickets, reservations, reminders..."
          />
        </Form.Item>
      </Form>
    </Modal>
  );
}
