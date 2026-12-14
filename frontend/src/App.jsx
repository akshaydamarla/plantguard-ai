import { PlantProvider } from "./context/PlantContext.jsx";
import { AppRoutes } from "./routes/AppRoutes.jsx";
import DashboardLayout from "./layouts/DashboardLayout.jsx";

export default function App() {
  return (
    <PlantProvider>
      <AppRoutes layout={<DashboardLayout />} />
    </PlantProvider>
  );
}
