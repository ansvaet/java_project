import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider, RequireAuth } from './auth.jsx'
import Layout from './components/Layout.jsx'
import Login from './pages/Login.jsx'
import Register from './pages/Register.jsx'
import VesselList from './pages/VesselList.jsx'
import VesselView from './pages/VesselView.jsx'
import VesselForm from './pages/VesselForm.jsx'
import CompanyList from './pages/CompanyList.jsx'
import CompanyForm from './pages/CompanyForm.jsx'
import PortList from './pages/PortList.jsx'
import PortForm from './pages/PortForm.jsx'
import Identify from './pages/Identify.jsx'
import NotFound from './pages/NotFound.jsx'

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />

          <Route element={<RequireAuth><Layout /></RequireAuth>}>
            <Route path="/" element={<Navigate to="/vessels" replace />} />
            <Route path="/vessels" element={<VesselList />} />
            <Route path="/vessels/new" element={<RequireAuth admin><VesselForm /></RequireAuth>} />
            <Route path="/vessels/:id" element={<VesselView />} />
            <Route path="/vessels/:id/edit" element={<RequireAuth admin><VesselForm /></RequireAuth>} />
            <Route path="/companies" element={<CompanyList />} />
            <Route path="/companies/new" element={<RequireAuth admin><CompanyForm /></RequireAuth>} />
            <Route path="/companies/:id/edit" element={<RequireAuth admin><CompanyForm /></RequireAuth>} />
            <Route path="/ports" element={<PortList />} />
            <Route path="/ports/new" element={<RequireAuth admin><PortForm /></RequireAuth>} />
            <Route path="/ports/:id/edit" element={<RequireAuth admin><PortForm /></RequireAuth>} />
            <Route path="/identify" element={<Identify />} />
            <Route path="*" element={<NotFound />} />
          </Route>
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  )
}
