interface ChurnData {
  filePath: string;
  touchCount: number;
  churnPercentage: number;
}

export function ChurnScoreTable({ data }: { data: ChurnData[] }) {
  if (!data || data.length === 0) {
    return (
      <div className="p-8 text-center bg-gray-50 rounded-lg border border-dashed border-gray-200">
        <p className="text-gray-500">No churn data available.</p>
      </div>
    );
  }

  return (
    <div className="overflow-x-auto rounded-lg border border-gray-200 shadow-sm">
      <table className="min-w-full divide-y divide-gray-200 text-sm">
        <thead className="bg-gray-50">
          <tr>
            <th scope="col" className="px-6 py-3 text-left font-medium text-gray-500 uppercase tracking-wider">File Path</th>
            <th scope="col" className="px-6 py-3 text-right font-medium text-gray-500 uppercase tracking-wider">Touch Count</th>
            <th scope="col" className="px-6 py-3 text-right font-medium text-gray-500 uppercase tracking-wider">Churn %</th>
          </tr>
        </thead>
        <tbody className="bg-white divide-y divide-gray-200">
          {data.map((item, i) => (
            <tr key={i} className="hover:bg-gray-50">
              <td className="px-6 py-4 whitespace-nowrap text-gray-900 font-mono text-xs">{item.filePath}</td>
              <td className="px-6 py-4 whitespace-nowrap text-gray-500 text-right">{item.touchCount}</td>
              <td className="px-6 py-4 whitespace-nowrap text-right">
                <span className={`px-2 py-1 rounded-full text-xs font-medium ${
                  item.churnPercentage > 20 ? 'bg-red-100 text-red-800' : 'bg-gray-100 text-gray-800'
                }`}>
                  {item.churnPercentage.toFixed(1)}%
                </span>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
