import { Routes, Route } from "react-router-dom";
import Login from "./pages/Login";
import Register from "./pages/Register";
import Dashboard from "./pages/Dashboard";
import CreateTask from "./pages/CreateTask";
import EditTask from "./pages/EditTask";
import Groups from "./pages/Groups";
import ImportPage from "./pages/ImportPage";
import Settings from "./pages/Settings";

function App() {
  return (
    <Routes>
      <Route path="/" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route path="/dashboard" element={<Dashboard />} />
      <Route path="/create" element={<CreateTask />} />
      <Route path="/edit/:id" element={<EditTask />} />
      <Route path="/groups" element={<Groups />} />
      <Route path="/import" element={<ImportPage />} />
      <Route path="/settings" element={<Settings />} />
    </Routes>
  );
}

export default App;
