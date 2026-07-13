import React from 'react';
import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider, useAuth } from './store/auth';
import { Login } from './pages/Login';
import { Register } from './pages/Register';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { Loader2, LogOut, LayoutDashboard, MessageSquare } from 'lucide-react';

const queryClient = new QueryClient();

// A simple placeholder Dashboard component for verification
const Dashboard = () => {
  const { user, logout } = useAuth();
  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 flex flex-col">
      <header className="border-b border-slate-800 bg-slate-900/50 backdrop-blur-md px-6 py-4 flex justify-between items-center">
        <div className="flex items-center gap-2">
          <LayoutDashboard className="text-blue-500" size={24} />
          <span className="text-lg font-bold text-white">FinPilot Dashboard</span>
        </div>
        <div className="flex items-center gap-4">
          <span className="text-sm text-slate-400">Welcome, <strong className="text-slate-200">{user?.fullName}</strong></span>
          <button
            onClick={logout}
            className="flex items-center gap-1.5 px-3 py-1.5 border border-slate-800 rounded-lg text-sm bg-slate-950 hover:bg-slate-900 text-slate-400 hover:text-white transition-all"
          >
            <LogOut size={16} />
            <span>Sign Out</span>
          </button>
        </div>
      </header>
      <main className="flex-1 flex flex-col justify-center items-center p-6 text-center">
        <div className="max-w-md bg-slate-900/40 border border-slate-800/80 rounded-2xl p-8 shadow-xl">
          <MessageSquare className="text-blue-500 mx-auto mb-4" size={48} />
          <h2 className="text-2xl font-bold text-white mb-2">Frontend Scaffolding Complete!</h2>
          <p className="text-slate-400 mb-6">
            In Module 8 (Dashboard) and Module 9 (AI Chat UI), we will replace this placeholder dashboard with active expense trackers, budget bars, and a live AI agent chatbot panel.
          </p>
          <div className="text-xs text-slate-500 font-mono">
            User Session: ID {user?.id} &bull; Email {user?.email}
          </div>
        </div>
      </main>
    </div>
  );
};

// Route security guard that checks if the session is authenticated
const ProtectedRoute: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { isAuthenticated, isLoading } = useAuth();

  if (isLoading) {
    return (
      <div className="min-h-screen bg-slate-950 flex flex-col justify-center items-center text-slate-400">
        <Loader2 className="animate-spin text-blue-500 mb-4" size={40} />
        <span>Syncing session details...</span>
      </div>
    );
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  return <>{children}</>;
};

// Route guard that redirects to dashboard if already authenticated
const PublicRoute: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { isAuthenticated, isLoading } = useAuth();

  if (isLoading) {
    return (
      <div className="min-h-screen bg-slate-950 flex flex-col justify-center items-center text-slate-400">
        <Loader2 className="animate-spin text-blue-500 mb-4" size={40} />
        <span>Checking auth status...</span>
      </div>
    );
  }

  if (isAuthenticated) {
    return <Navigate to="/" replace />;
  }

  return <>{children}</>;
};

function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <Router>
          <Routes>
            <Route
              path="/login"
              element={
                <PublicRoute>
                  <Login />
                </PublicRoute>
              }
            />
            <Route
              path="/register"
              element={
                <PublicRoute>
                  <Register />
                </PublicRoute>
              }
            />
            <Route
              path="/"
              element={
                <ProtectedRoute>
                  <Dashboard />
                </ProtectedRoute>
              }
            />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </Router>
      </AuthProvider>
    </QueryClientProvider>
  );
}

export default App;
