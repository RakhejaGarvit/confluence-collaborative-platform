import { Navigate } from 'react-router-dom';
import { useAuthStore } from '../store/authStore';

const ProtectedRoute = ({ children }) => {
//   const isAuthenticated = useAuthStore((state) => state.isAuthenticated);
const { isAuthenticated, isInitialized } = useAuthStore((state) => ({
  isAuthenticated: state.isAuthenticated,
  isInitialized: state.isInitialized,
}));

if (!isInitialized) {
  return null; // auth initialize hone ka wait
}

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  return children;
};

export default ProtectedRoute;
