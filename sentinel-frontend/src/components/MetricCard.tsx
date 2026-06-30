import { ArrowUpRight, ArrowDownRight, Minus } from 'lucide-react';
import { StatusBadge } from './StatusBadge';

interface MetricCardProps {
  title: string;
  value: string | number;
  unit: string;
  trend: 'up' | 'down' | 'flat';
  status: 'ELITE' | 'HIGH' | 'MEDIUM' | 'LOW';
}

export function MetricCard({ title, value, unit, trend, status }: MetricCardProps) {
  return (
    <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-6 flex flex-col gap-4">
      <div className="flex justify-between items-start">
        <h3 className="text-sm font-medium text-gray-500">{title}</h3>
        <StatusBadge status={status} />
      </div>
      
      <div className="flex items-baseline gap-2">
        <span className="text-3xl font-bold text-gray-900">{value}</span>
        <span className="text-sm text-gray-500">{unit}</span>
      </div>

      <div className="flex items-center text-sm mt-auto">
        {trend === 'up' && <ArrowUpRight className="w-4 h-4 text-green-500 mr-1" />}
        {trend === 'down' && <ArrowDownRight className="w-4 h-4 text-red-500 mr-1" />}
        {trend === 'flat' && <Minus className="w-4 h-4 text-gray-400 mr-1" />}
        <span className="text-gray-500">vs previous period</span>
      </div>
    </div>
  );
}
