"use client";

import { useSession } from "next-auth/react";
import useSWR from "swr";
import { getAlerts, acknowledgeAlert, Alert } from "@/lib/api";
import { AlertRow } from "@/components/AlertRow";
import { useState } from "react";
import { RepoSelector } from "@/components/RepoSelector";

export default function AlertsPage() {
  const { data: session } = useSession();
  const [selectedRepo, setSelectedRepo] = useState<string | null>(null);
  const [statusFilter, setStatusFilter] = useState<string>('ALL');

  const { data: alerts, error, isLoading, mutate } = useSWR<Alert[]>(
    selectedRepo && session?.sentinelToken ? ["alerts", selectedRepo] : null,
    () => getAlerts(selectedRepo!, session!.sentinelToken!),
    { refreshInterval: 30000 }
  );

  const handleAcknowledge = async (alertId: string) => {
    if (!alerts || !session?.sentinelToken) return;
    
    // Optimistic UI update
    mutate(
      alerts.map(a => a.alertId === alertId ? { ...a, status: 'ACKNOWLEDGED' } : a),
      false
    );

    try {
      await acknowledgeAlert(alertId, session.sentinelToken);
      mutate(); // Revalidate
    } catch (err) {
      console.error("Failed to acknowledge alert", err);
      mutate(); // Revert on failure
    }
  };

  if (isLoading) return <div className="p-8">Loading alerts...</div>;
  if (error) return <div className="p-8 text-red-500">Failed to load alerts.</div>;

  const filteredAlerts = alerts?.filter(a => statusFilter === 'ALL' || a.status === statusFilter) || [];

  return (
    <div className="flex flex-col gap-6 max-w-7xl mx-auto">
      <div className="flex justify-between items-center bg-white p-4 rounded-xl shadow-sm border border-gray-100">
        <h1 className="text-xl font-bold text-gray-900">Alert Management</h1>
        <div className="flex items-center gap-6">
          <div className="flex items-center gap-2">
            <label className="text-sm font-medium text-gray-700">Status:</label>
            <select
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              className="block w-32 rounded-md border-gray-300 shadow-sm focus:border-indigo-500 focus:ring-indigo-500 sm:text-sm p-2 border"
            >
              <option value="ALL">All</option>
              <option value="OPEN">Open</option>
              <option value="ACKNOWLEDGED">Acknowledged</option>
              <option value="RESOLVED">Resolved</option>
            </select>
          </div>
          <RepoSelector selectedRepo={selectedRepo} onRepoChange={setSelectedRepo} />
        </div>
      </div>

      <div className="bg-white rounded-xl shadow-sm border border-gray-200 overflow-hidden">
        {filteredAlerts.length === 0 ? (
          <div className="p-12 text-center flex flex-col items-center justify-center">
            <div className="w-16 h-16 bg-green-50 rounded-full flex items-center justify-center mb-4">
              <svg className="w-8 h-8 text-green-500" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M5 13l4 4L19 7" />
              </svg>
            </div>
            <h3 className="text-lg font-medium text-gray-900">All clear</h3>
            <p className="text-gray-500 mt-1">No alerts found for the selected filters.</p>
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-gray-200">
              <thead className="bg-gray-50">
                <tr>
                  <th scope="col" className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Repository</th>
                  <th scope="col" className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Rule</th>
                  <th scope="col" className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Severity</th>
                  <th scope="col" className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Message</th>
                  <th scope="col" className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Triggered At</th>
                  <th scope="col" className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Status</th>
                  <th scope="col" className="px-6 py-3 text-right text-xs font-medium text-gray-500 uppercase tracking-wider">Action</th>
                </tr>
              </thead>
              <tbody className="bg-white divide-y divide-gray-200">
                {filteredAlerts.map(alert => (
                  <AlertRow key={alert.alertId} alert={alert} onAcknowledge={handleAcknowledge} />
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
