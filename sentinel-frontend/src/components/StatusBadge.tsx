export function StatusBadge({ status }: { status: 'ELITE' | 'HIGH' | 'MEDIUM' | 'LOW' }) {
  const styles = {
    ELITE: 'bg-indigo-100 text-indigo-800',
    HIGH: 'bg-green-100 text-green-800',
    MEDIUM: 'bg-yellow-100 text-yellow-800',
    LOW: 'bg-red-100 text-red-800',
  };

  return (
    <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium ${styles[status]}`}>
      {status}
    </span>
  );
}
