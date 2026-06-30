interface TimeWindowSelectorProps {
  window: string;
  setWindow: (window: string) => void;
}

export function TimeWindowSelector({ window, setWindow }: TimeWindowSelectorProps) {
  const windows = ['LAST_24H', 'LAST_7D', 'LAST_30D'];

  return (
    <div className="flex bg-gray-100 p-1 rounded-md">
      {windows.map(w => (
        <button
          key={w}
          onClick={() => setWindow(w)}
          className={`px-3 py-1.5 text-xs font-medium rounded-md transition-colors ${
            window === w ? 'bg-white shadow-sm text-gray-900' : 'text-gray-500 hover:text-gray-700'
          }`}
        >
          {w.replace('LAST_', '').replace('H', ' Hours').replace('D', ' Days')}
        </button>
      ))}
    </div>
  );
}
