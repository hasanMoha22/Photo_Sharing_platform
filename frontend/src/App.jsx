import React from 'react'
import { Routes, Route, Navigate } from 'react-router-dom'
import { useAuth } from './context/AuthContext'

import Login from './pages/Login'
import Register from './pages/Register'
import ProtectedRoute from './components/ProtectedRoute'

import AdminDashboard from './pages/admin/AdminDashboard'
import AdminEvents from './pages/admin/AdminEvents'
import AdminEventDetail from './pages/admin/AdminEventDetail'

import TeamDashboard from './pages/team/TeamDashboard'
import TeamEvents from './pages/team/TeamEvents'
import TeamEventDetail from './pages/team/TeamEventDetail'

import CustomerGallery from './pages/customer/CustomerGallery'

function RootRedirect() {
  const { isAuthenticated, currentUser, loading } = useAuth()
  if (loading) return null
  if (!isAuthenticated) return <Navigate to="/login" replace />
  return <Navigate to={currentUser.role === 'ADMIN' ? '/admin/dashboard' : '/team/dashboard'} replace />
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />

      {/* Admin */}
      <Route path="/admin/dashboard" element={<ProtectedRoute role="ADMIN"><AdminDashboard /></ProtectedRoute>} />
      <Route path="/admin/events" element={<ProtectedRoute role="ADMIN"><AdminEvents /></ProtectedRoute>} />
      <Route path="/admin/events/:id" element={<ProtectedRoute role="ADMIN"><AdminEventDetail /></ProtectedRoute>} />

      {/* Team Member */}
      <Route path="/team/dashboard" element={<ProtectedRoute role="TEAM_MEMBER"><TeamDashboard /></ProtectedRoute>} />
      <Route path="/team/events" element={<ProtectedRoute role="TEAM_MEMBER"><TeamEvents /></ProtectedRoute>} />
      <Route path="/team/events/:id" element={<ProtectedRoute role="TEAM_MEMBER"><TeamEventDetail /></ProtectedRoute>} />

      {/* Customer — no login required */}
      <Route path="/gallery/:shareToken" element={<CustomerGallery />} />

      <Route path="/" element={<RootRedirect />} />
      <Route path="*" element={<RootRedirect />} />
    </Routes>
  )
}
