"use client";

import { BarChart, Bar, Cell, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer } from 'recharts';

interface DeployData {
  date: string;
  count: number;
}

export function DeploymentFrequencyChart({ data }: { data: DeployData[] }) {
  if (!data || data.length === 0) {
    return (
      <div className="h-64 flex items-center justify-center bg-gray-50 rounded-lg border border-dashed border-gray-200">
        <p className="text-gray-500 text-sm">No deployment data available for this period.</p>
      </div>
    );
  }

  // Color logic based on DORA tiers:
  // ELITE >= 1/day, HIGH >= 1/week, MEDIUM >= 1/month, LOW < 1/month
  // Since each bar is a day:
  // count >= 1 -> ELITE (Green)
  // count == 0 -> LOW (Red)? Actually if we only show days with deployments, it's 1 or more.
  // But let's color code: >= 1 green, 0 red
  const getColor = (count: number) => {
    if (count >= 1) return '#22c55e'; // green-500
    return '#ef4444'; // red-500
  };

  return (
    <div className="h-64 w-full">
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={data} margin={{ top: 5, right: 20, bottom: 5, left: 0 }}>
          <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#f0f0f0" />
          <XAxis 
            dataKey="date" 
            axisLine={false} 
            tickLine={false} 
            tick={{ fill: '#6b7280', fontSize: 12 }} 
            dy={10}
          />
          <YAxis 
            axisLine={false} 
            tickLine={false} 
            tick={{ fill: '#6b7280', fontSize: 12 }} 
            dx={-10}
            allowDecimals={false}
          />
          <Tooltip 
            cursor={{ fill: '#f3f4f6' }}
            contentStyle={{ borderRadius: '8px', border: 'none', boxShadow: '0 4px 6px -1px rgb(0 0 0 / 0.1)' }}
          />
          <Bar dataKey="count" radius={[4, 4, 0, 0]}>
            {data.map((entry, index) => (
              <Cell key={`cell-${index}`} fill={getColor(entry.count)} />
            ))}
          </Bar>
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}
