import { useEffect, useState } from "react";

import {
  Alert,
  Button,
  Card,
  Col,
  DatePicker,
  Empty,
  Form,
  Input,
  Modal,
  Row,
  Space,
  Spin,
  Tag,
  Typography,
  message,
} from "antd";

import {
  PlusOutlined,
  EnvironmentOutlined,
  CalendarOutlined,
  ArrowRightOutlined,
  CompassOutlined,
} from "@ant-design/icons";

import { useNavigate } from "react-router-dom";

import type { Dayjs } from "dayjs";

import { tripApi } from "../api/trip";
import { useAuth } from "../context/AuthContext";
import { getErrorMessage } from "../utils/error";

import type { Trip } from "../types";

const { Title, Text, Paragraph } = Typography;

interface TripFormValues {
  name: string;
  destination: string;
  dates: [Dayjs, Dayjs];
}

export default function DashboardPage() {
  const { user } = useAuth();
  const navigate = useNavigate();

  const [trips, setTrips] = useState<Trip[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [modalOpen, setModalOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const [form] = Form.useForm<TripFormValues>();
  const [messageApi, contextHolder] = message.useMessage();

  async function loadTrips() {
    setLoading(true);
    setError("");

    try {
      const data = await tripApi.getTrips();
      setTrips(data);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    void loadTrips();
  }, []);

  async function handleCreateTrip(values: TripFormValues) {
    setSubmitting(true);

    try {
      const trip = await tripApi.createTrip({
        name: values.name.trim(),
        destination: values.destination.trim(),
        startDate: values.dates[0].format("YYYY-MM-DD"),
        endDate: values.dates[1].format("YYYY-MM-DD"),
      });

      setTrips((previous) => [...previous, trip]);

      setModalOpen(false);
      form.resetFields();

      messageApi.success("Trip created successfully!");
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

  return (
    <div className="dashboard-page">
      {contextHolder}

      <div className="dashboard-hero">
        <div>
          <Tag color="blue">YOUR TRAVEL WORKSPACE</Tag>

          <Title level={1}>Welcome, {user?.displayName}</Title>

          <Paragraph>
            Discover new destinations, organize your itinerary, and plan
            adventures together.
          </Paragraph>

          <Button
            type="primary"
            size="large"
            icon={<PlusOutlined />}
            onClick={() => setModalOpen(true)}
          >
            Create a trip
          </Button>
        </div>

        <CompassOutlined className="hero-icon" />
      </div>

      <div className="section-heading">
        <div>
          <Title level={2}>My Trips</Title>

          <Text type="secondary">
            {trips.length} {trips.length === 1 ? "trip" : "trips"}
          </Text>
        </div>

        <Button icon={<PlusOutlined />} onClick={() => setModalOpen(true)}>
          New trip
        </Button>
      </div>

      {error && (
        <Alert
          type="error"
          message={error}
          showIcon
          action={
            <Button size="small" onClick={loadTrips}>
              Retry
            </Button>
          }
          style={{ marginBottom: 24 }}
        />
      )}

      {loading ? (
        <div className="page-loading">
          <Spin size="large" />
        </div>
      ) : !error && trips.length === 0 ? (
        <Card>
          <Empty description="No trips yet">
            <Button type="primary" onClick={() => setModalOpen(true)}>
              Plan your first trip
            </Button>
          </Empty>
        </Card>
      ) : (
        <Row gutter={[24, 24]}>
          {trips.map((trip) => (
            <Col xs={24} sm={12} lg={8} key={trip.id}>
              <Card
                hoverable
                className="trip-card"
                onClick={() => navigate(`/trips/${trip.id}`)}
                cover={
                  <div className="trip-card-cover">
                    <EnvironmentOutlined />
                    <span>{trip.destination}</span>
                  </div>
                }
              >
                <Title level={4}>{trip.name}</Title>

                <Space direction="vertical">
                  <Text type="secondary">
                    <EnvironmentOutlined /> {trip.destination}
                  </Text>

                  <Text type="secondary">
                    <CalendarOutlined /> {trip.startDate} — {trip.endDate}
                  </Text>
                </Space>

                <div className="trip-card-footer">
                  <Button
                    type="link"
                    onClick={(event) => {
                      event.stopPropagation();
                      navigate(`/trips/${trip.id}`);
                    }}
                  >
                    View itinerary <ArrowRightOutlined />
                  </Button>
                </div>
              </Card>
            </Col>
          ))}
        </Row>
      )}

      <Modal
        title="Create a new trip"
        open={modalOpen}
        onCancel={closeModal}
        onOk={() => form.submit()}
        okText="Create trip"
        confirmLoading={submitting}
        maskClosable={!submitting}
        cancelButtonProps={{ disabled: submitting }}
        closable={!submitting}
      >
        <Form<TripFormValues>
          form={form}
          layout="vertical"
          onFinish={handleCreateTrip}
          style={{ marginTop: 24 }}
        >
          <Form.Item
            name="name"
            label="Trip name"
            rules={[
              {
                required: true,
                whitespace: true,
                message: "Please enter a trip name.",
              },
              { max: 100 },
            ]}
          >
            <Input placeholder="Seattle Winter Adventure" />
          </Form.Item>

          <Form.Item
            name="destination"
            label="Destination"
            rules={[
              {
                required: true,
                whitespace: true,
                message: "Please enter a destination.",
              },
              { max: 255 },
            ]}
          >
            <Input placeholder="Seattle, Washington" />
          </Form.Item>

          <Form.Item
            name="dates"
            label="Travel dates"
            rules={[
              {
                required: true,
                message: "Please select your travel dates.",
              },
            ]}
          >
            <DatePicker.RangePicker
              style={{ width: "100%" }}
              format="YYYY-MM-DD"
            />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
