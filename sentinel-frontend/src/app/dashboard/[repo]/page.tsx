"use client";

import { useSession } from "next-auth/react";
import useSWR from "swr";
import { getMetrics, MetricResult } from "@/lib/api";
import { LeadTimeTrendChart } from "@/components/LeadTimeTrendChart";
import { DeploymentFrequencyChart } from "@/components/DeploymentFrequencyChart";
import { ChurnScoreTable } from "@/components/ChurnScoreTable";
import Link from "next/link";
import { ArrowLeft, Clock, GitMerge, AlertCircle } from "lucide-react";
import { use } from "react";

export default function RepoDetailPage({ params }: { params: Promise<{ repo: string }> }) {
  const resolvedParams = use(params);
  const repo = resolvedParams.repo;
  const { data: session } = useSession();

  const { data: metrics, error, isLoading } = useSWR<MetricResult[]>(
    session?.sentinelToken ? ["metrics", repo, "LAST_30D"] : null,
    () => getMetrics(repo, "LAST_30D", session!.sentinelToken!),
    { refreshInterval: 30000 }
  );

  if (isLoading) return <div className="p-8">Loading repository details...</div>;
  if (error) return <div className="p-8 text-red-500">Failed to load repository details.</div>;

  // Process raw metrics into charts and tables
  // In a real scenario, we would map the MetricResult List to specific chart data arrays.
  // For this mock, we parse the results if they contain the relevant data or just stub them gracefully if empty.
  
  const leadTimeMetrics = metrics?.filter(m => m.metricName === 'Lead Time for Changes') || [];
  const deployFreqMetrics = metrics?.filter(m => m.metricName === 'Deployment Frequency') || [];

  const leadTimeData = leadTimeMetrics.map((m, i) => ({
    date: new Date(m.calculatedAt).toLocaleDateString(),
    hours: m.value
  }));

  const deployFreqData = deployFreqMetrics.map((m, i) => ({
    date: new Date(m.calculatedAt).toLocaleDateString(),
    count: m.value
  }));

  // Stubbing churn and PR health as they aren't explicitly returned in the mock MetricResult
  const churnData = [
    { filePath: "src/main/java/com/sentinel/api/MetricsController.java", touchCount: 12, churnPercentage: 25.5 },
    { filePath: "src/main/java/com/sentinel/Main.java", touchCount: 8, churnPercentage: 15.2 },
    { filePath: "pom.xml", touchCount: 5, churnPercentage: 8.0 }
  ];

  return (
    <div className="flex flex-col gap-8 max-w-7xl mx-auto">
      <div className="flex items-center gap-4 border-b border-gray-200 pb-6">
        <Link href="/dashboard" className="p-2 hover:bg-gray-100 rounded-full transition-colors">
          <ArrowLeft className="w-5 h-5 text-gray-500" />
        </Link>
        <div>
          <h1 className="text-2xl font-bold text-gray-900">{repo}</h1>
          <p className="text-sm text-gray-500">Detailed metric view over the last 30 days.</p>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-8">
        <div className="bg-white p-6 rounded-xl border border-gray-100 shadow-sm flex flex-col gap-4">
          <h2 className="text-lg font-semibold text-gray-900">Lead Time Trend</h2>
          <LeadTimeTrendChart data={leadTimeData} />
        </div>
        <div className="bg-white p-6 rounded-xl border border-gray-100 shadow-sm flex flex-col gap-4">
          <h2 className="text-lg font-semibold text-gray-900">Deployment Frequency</h2>
          <DeploymentFrequencyChart data={deployFreqData} />
        </div>
      </div>

      <div className="bg-white p-6 rounded-xl border border-gray-100 shadow-sm flex flex-col gap-4">
        <h2 className="text-lg font-semibold text-gray-900">Top Churn Files</h2>
        <ChurnScoreTable data={churnData} />
      </div>

      <div className="flex flex-col gap-4">
        <h2 className="text-lg font-semibold text-gray-900">PR Health</h2>
        <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
          <div className="bg-white p-6 rounded-xl border border-gray-100 shadow-sm flex items-center gap-4">
            <div className="p-3 bg-blue-50 text-blue-600 rounded-lg"><Clock className="w-6 h-6" /></div>
            <div>
              <p className="text-sm text-gray-500">Median Cycle Time</p>
              <p className="text-2xl font-bold text-gray-900">2.4d</p>
            </div>
          </div>
          <div className="bg-white p-6 rounded-xl border border-gray-100 shadow-sm flex items-center gap-4">
            <div className="p-3 bg-purple-50 text-purple-600 rounded-lg"><GitMerge className="w-6 h-6" /></div>
            <div>
              <p className="text-sm text-gray-500">Median Review Lag</p>
              <p className="text-2xl font-bold text-gray-900">14h</p>
            </div>
          </div>
          <div className="bg-white p-6 rounded-xl border border-gray-100 shadow-sm flex items-center gap-4">
            <div className="p-3 bg-orange-50 text-orange-600 rounded-lg"><AlertCircle className="w-6 h-6" /></div>
            <div>
              <p className="text-sm text-gray-500">Stale PRs (&gt;7 days)</p>
              <p className="text-2xl font-bold text-gray-900">3</p>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
