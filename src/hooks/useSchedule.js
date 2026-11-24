import { useState, useEffect, useCallback } from "react";
import { useAuth } from "../context/AuthContext";
import api from "../services/api";

export function useSchedule() {
  const { token } = useAuth();
  const [schedule, setSchedule] = useState(null);
  const [loading, setLoading] = useState(true);
  const [generating, setGenerating] = useState(false);
  const [error, setError] = useState(null);

  useEffect(() => {
    if (!token) return;
    let cancelled = false;
    (async () => {
      try {
        const s = await api.getSchedule();
        if (!cancelled) {
          setSchedule(s);
          setError(null);
        }
      } catch (err) {
        if (cancelled) return;
        if (err.status === 404) setSchedule(null);
        else setError(err.message);
      } finally {
        if (!cancelled) setLoading(false);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [token]);

  const generate = useCallback(async (hoursPerDay = 2) => {
    setGenerating(true);
    setError(null);
    try {
      setSchedule(await api.generateSchedule(hoursPerDay));
    } catch (err) {
      setError(err.message);
    } finally {
      setGenerating(false);
    }
  }, []);

  return { schedule, loading, generating, error, generate };
}
