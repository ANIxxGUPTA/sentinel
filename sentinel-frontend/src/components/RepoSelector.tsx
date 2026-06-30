import { useState, useEffect } from 'react';

interface RepoSelectorProps {
  onRepoChange: (repo: string) => void;
  selectedRepo: string | null;
}

export function RepoSelector({ onRepoChange, selectedRepo }: RepoSelectorProps) {
  const [repos, setRepos] = useState<string[]>(['sentinel-backend', 'sentinel-frontend']);

  // Simulate fetching repos from API / GraphQL since we don't have a direct REST endpoint for just repos
  // The GraphQL schema does have `repos: [String!]!` but we're mainly focusing on SWR/REST.
  
  useEffect(() => {
    const saved = localStorage.getItem('selectedRepo');
    if (saved && repos.includes(saved) && !selectedRepo) {
      onRepoChange(saved);
    } else if (!selectedRepo && repos.length > 0) {
      onRepoChange(repos[0]);
    }
  }, [repos, selectedRepo, onRepoChange]);

  const handleChange = (e: React.ChangeEvent<HTMLSelectElement>) => {
    const val = e.target.value;
    localStorage.setItem('selectedRepo', val);
    onRepoChange(val);
  };

  return (
    <div className="flex items-center gap-2">
      <label htmlFor="repo-select" className="text-sm font-medium text-gray-700">Repository:</label>
      <select
        id="repo-select"
        value={selectedRepo || ''}
        onChange={handleChange}
        className="block w-48 rounded-md border-gray-300 shadow-sm focus:border-indigo-500 focus:ring-indigo-500 sm:text-sm p-2 border"
      >
        {repos.map(r => (
          <option key={r} value={r}>{r}</option>
        ))}
      </select>
    </div>
  );
}
