import { useState } from "react";

import { Alert, Button, Card, Form, Input, Typography } from "antd";

import {
  UserOutlined,
  MailOutlined,
  LockOutlined,
  CompassOutlined,
} from "@ant-design/icons";

import { Link, Navigate, useNavigate } from "react-router-dom";

import { useAuth } from "../context/AuthContext";
import { getErrorMessage } from "../utils/error";

import type { RegisterRequest } from "../types";

const { Title, Text } = Typography;

interface RegisterFormValues extends RegisterRequest {
  confirmPassword: string;
}

export default function RegisterPage() {
  const { register, isAuthenticated } = useAuth();

  const navigate = useNavigate();

  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");

  if (isAuthenticated) {
    return <Navigate to="/trips" replace />;
  }

  async function handleRegister(values: RegisterFormValues) {
    setSubmitting(true);
    setError("");

    try {
      await register({
        email: values.email,
        password: values.password,
        displayName: values.displayName,
      });

      navigate("/trips", { replace: true });
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="auth-page">
      <Card className="auth-card">
        <div className="auth-brand">
          <CompassOutlined
            style={{
              fontSize: 42,
              color: "#2563eb",
            }}
          />

          <Title level={2}>Roamly</Title>

          <Text type="secondary">Your next adventure starts here.</Text>
        </div>

        <Title level={3}>Create your account</Title>

        {error && (
          <Alert
            type="error"
            message={error}
            showIcon
            style={{ marginBottom: 20 }}
          />
        )}

        <Form<RegisterFormValues>
          layout="vertical"
          onFinish={handleRegister}
          requiredMark={false}
        >
          <Form.Item
            label="Display name"
            name="displayName"
            rules={[
              {
                required: true,
                whitespace: true,
                message: "Please enter your name.",
              },
              {
                max: 100,
                message: "Name is too long.",
              },
            ]}
          >
            <Input
              size="large"
              prefix={<UserOutlined />}
              placeholder="Your name"
              autoComplete="name"
            />
          </Form.Item>

          <Form.Item
            label="Email"
            name="email"
            rules={[
              {
                required: true,
                message: "Please enter your email.",
              },
              {
                type: "email",
                message: "Please enter a valid email.",
              },
            ]}
          >
            <Input
              size="large"
              prefix={<MailOutlined />}
              placeholder="you@example.com"
              autoComplete="email"
            />
          </Form.Item>

          <Form.Item
            label="Password"
            name="password"
            rules={[
              {
                required: true,
                message: "Please enter a password.",
              },
              {
                min: 8,
                message: "Use at least 8 characters.",
              },
              {
                max: 72,
                message: "Use no more than 72 characters.",
              },
              {
                validator: (_, value) => {
                  if (value && new TextEncoder().encode(value).length > 72) {
                    return Promise.reject(
                      new Error("Password exceeds 72 bytes."),
                    );
                  }

                  return Promise.resolve();
                },
              },
            ]}
          >
            <Input.Password
              size="large"
              prefix={<LockOutlined />}
              placeholder="Create a password"
              autoComplete="new-password"
            />
          </Form.Item>

          <Form.Item
            label="Confirm password"
            name="confirmPassword"
            dependencies={["password"]}
            rules={[
              {
                required: true,
                message: "Please confirm your password.",
              },
              ({ getFieldValue }) => ({
                validator(_, value) {
                  if (!value || getFieldValue("password") === value) {
                    return Promise.resolve();
                  }

                  return Promise.reject(new Error("Passwords do not match."));
                },
              }),
            ]}
          >
            <Input.Password
              size="large"
              prefix={<LockOutlined />}
              placeholder="Confirm your password"
              autoComplete="new-password"
            />
          </Form.Item>

          <Button
            type="primary"
            htmlType="submit"
            size="large"
            block
            loading={submitting}
          >
            Create account
          </Button>
        </Form>

        <div className="auth-footer">
          <Text type="secondary">Already have an account? </Text>

          <Link to="/login">Sign in</Link>
        </div>
      </Card>
    </div>
  );
}
