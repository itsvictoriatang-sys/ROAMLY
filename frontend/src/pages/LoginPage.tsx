import { useState } from "react";

import { Alert, Button, Card, Form, Input, Typography } from "antd";

import { MailOutlined, LockOutlined, CompassOutlined } from "@ant-design/icons";

import { Link, Navigate, useNavigate } from "react-router-dom";

import { useAuth } from "../context/AuthContext";
import { getErrorMessage } from "../utils/error";

import type { LoginRequest } from "../types";

const { Title, Text } = Typography;

export default function LoginPage() {
  const { login, isAuthenticated } = useAuth();

  const navigate = useNavigate();

  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");

  if (isAuthenticated) {
    return <Navigate to="/trips" replace />;
  }

  async function handleLogin(values: LoginRequest) {
    setSubmitting(true);
    setError("");

    try {
      await login(values);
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

          <Text type="secondary">Plan together. Travel better.</Text>
        </div>

        <Title level={3}>Welcome back</Title>

        {error && (
          <Alert
            type="error"
            message={error}
            showIcon
            style={{ marginBottom: 20 }}
          />
        )}

        <Form<LoginRequest>
          layout="vertical"
          onFinish={handleLogin}
          requiredMark={false}
        >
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
                message: "Please enter your password.",
              },
            ]}
          >
            <Input.Password
              size="large"
              prefix={<LockOutlined />}
              placeholder="Enter your password"
              autoComplete="current-password"
            />
          </Form.Item>

          <Button
            type="primary"
            htmlType="submit"
            size="large"
            block
            loading={submitting}
          >
            Sign in
          </Button>
        </Form>

        <div className="auth-footer">
          <Text type="secondary">Don't have an account? </Text>

          <Link to="/register">Create an account</Link>
        </div>
      </Card>
    </div>
  );
}
