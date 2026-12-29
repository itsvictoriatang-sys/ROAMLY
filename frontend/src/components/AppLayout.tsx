import { Avatar, Dropdown, Layout, Space, Typography } from "antd";

import type { MenuProps } from "antd";

import {
  CompassOutlined,
  LogoutOutlined,
  UserOutlined,
  DownOutlined,
} from "@ant-design/icons";

import { Link, Outlet, useNavigate } from "react-router-dom";

import { useAuth } from "../context/AuthContext";

const { Header, Content, Footer } = Layout;
const { Text } = Typography;

export default function AppLayout() {
  const { user, logout } = useAuth();

  const navigate = useNavigate();

  function handleLogout() {
    logout();
    navigate("/login", { replace: true });
  }

  const menuItems: MenuProps["items"] = [
    {
      key: "email",
      label: user?.email,
      disabled: true,
    },
    {
      type: "divider",
    },
    {
      key: "logout",
      label: "Sign out",
      icon: <LogoutOutlined />,
      danger: true,
      onClick: handleLogout,
    },
  ];

  return (
    <Layout className="app-layout">
      <Header className="app-header">
        <div className="header-left">
          <Link to="/trips" className="app-logo">
            <CompassOutlined />

            <span>Roamly</span>
          </Link>

          <Link to="/trips" className="nav-link">
            My Trips
          </Link>
        </div>

        <Dropdown menu={{ items: menuItems }} trigger={["click"]}>
          <button type="button" className="user-menu">
            <Space>
              <Avatar
                style={{
                  backgroundColor: "#2563eb",
                }}
                icon={<UserOutlined />}
              />

              <Text className="header-username">{user?.displayName}</Text>

              <DownOutlined
                style={{
                  fontSize: 11,
                  color: "#64748b",
                }}
              />
            </Space>
          </button>
        </Dropdown>
      </Header>

      <Content className="app-content">
        <Outlet />
      </Content>

      <Footer className="app-footer">
        Roamly © {new Date().getFullYear()} · Plan together. Travel better.
      </Footer>
    </Layout>
  );
}
