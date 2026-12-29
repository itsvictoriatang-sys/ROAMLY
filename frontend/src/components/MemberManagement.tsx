import { useState } from "react";

import {
  Avatar,
  Button,
  Card,
  Empty,
  Form,
  Input,
  Modal,
  Select,
  Space,
  Table,
  Tag,
  Typography,
  message,
} from "antd";

import type { TableColumnsType } from "antd";

import { UserAddOutlined, UserOutlined } from "@ant-design/icons";

import { tripApi } from "../api/trip";
import { getErrorMessage } from "../utils/error";

import type { TripMember, TripRole, AddMemberRequest } from "../types";

const { Title, Text } = Typography;

interface MemberManagementProps {
  tripId: number;
  members: TripMember[];
  currentRole: TripRole | null;
  onMembersChanged: () => Promise<void>;
}

const roleColors: Record<TripRole, string> = {
  OWNER: "gold",
  EDITOR: "blue",
  VIEWER: "default",
};

export default function MemberManagement({
  tripId,
  members,
  currentRole,
  onMembersChanged,
}: MemberManagementProps) {
  const [modalOpen, setModalOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const [form] = Form.useForm<AddMemberRequest>();
  const [messageApi, contextHolder] = message.useMessage();

  const isOwner = currentRole === "OWNER";

  async function handleAddMember(values: AddMemberRequest) {
    setSubmitting(true);

    try {
      await tripApi.addMember(tripId, {
        email: values.email.trim(),
        role: values.role,
      });

      setModalOpen(false);
      form.resetFields();

      messageApi.success("Member added successfully.");

      try {
        await onMembersChanged();
      } catch {
        messageApi.warning("Member added. Refresh to see the latest list.");
      }
    } catch (err) {
      messageApi.error(getErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  }

  function closeModal() {
    setModalOpen(false);
    form.resetFields();
  }

  const columns: TableColumnsType<TripMember> = [
    {
      title: "Member",
      key: "member",
      render: (_, member) => (
        <Space>
          <Avatar
            icon={<UserOutlined />}
            style={{ backgroundColor: "#2563eb" }}
          />

          <div>
            <Text strong>{member.displayName}</Text>

            <br />

            <Text type="secondary">{member.email}</Text>
          </div>
        </Space>
      ),
    },
    {
      title: "Role",
      dataIndex: "role",
      key: "role",
      render: (role: TripRole) => <Tag color={roleColors[role]}>{role}</Tag>,
    },
    {
      title: "Joined",
      dataIndex: "joinedAt",
      key: "joinedAt",
      render: (value: string) =>
        value ? new Date(value).toLocaleDateString() : "—",
    },
  ];

  return (
    <div className="member-management">
      {contextHolder}

      <div className="section-heading">
        <div>
          <Title level={3}>Trip Members</Title>

          <Text type="secondary">
            Manage your travel companions and their access.
          </Text>
        </div>

        {isOwner && (
          <Button
            type="primary"
            icon={<UserAddOutlined />}
            onClick={() => setModalOpen(true)}
          >
            Add member
          </Button>
        )}
      </div>

      <Card className="member-table-card">
        <Table<TripMember>
          rowKey="id"
          columns={columns}
          dataSource={members}
          pagination={false}
          scroll={{ x: 500 }}
          locale={{
            emptyText: <Empty description="No members found" />,
          }}
        />
      </Card>

      <Card title="Member permissions" style={{ marginTop: 24 }}>
        <Space direction="vertical" size="middle">
          <div>
            <Tag color="gold">OWNER</Tag>
            <Text>Manage members and modify the itinerary.</Text>
          </div>

          <div>
            <Tag color="blue">EDITOR</Tag>
            <Text>Create, edit, and delete itinerary items.</Text>
          </div>

          <div>
            <Tag>VIEWER</Tag>
            <Text>View the itinerary and trip members.</Text>
          </div>
        </Space>
      </Card>

      <Modal
        title="Add a trip member"
        open={modalOpen}
        onCancel={closeModal}
        onOk={() => form.submit()}
        okText="Add member"
        confirmLoading={submitting}
        maskClosable={!submitting}
        cancelButtonProps={{ disabled: submitting }}
        closable={!submitting}
      >
        <Form<AddMemberRequest>
          form={form}
          layout="vertical"
          onFinish={handleAddMember}
          initialValues={{ role: "EDITOR" }}
          style={{ marginTop: 24 }}
        >
          <Form.Item
            name="email"
            label="Member email"
            rules={[
              {
                required: true,
                message: "Please enter an email.",
              },
              {
                type: "email",
                message: "Please enter a valid email.",
              },
            ]}
          >
            <Input placeholder="friend@example.com" />
          </Form.Item>

          <Form.Item
            name="role"
            label="Permission"
            rules={[{ required: true }]}
          >
            <Select
              options={[
                {
                  value: "EDITOR",
                  label: "Editor — Can modify itinerary",
                },
                {
                  value: "VIEWER",
                  label: "Viewer — Read-only access",
                },
              ]}
            />
          </Form.Item>

          <Text type="secondary">
            The member must already have a Roamly account.
          </Text>
        </Form>
      </Modal>
    </div>
  );
}
