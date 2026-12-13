import { useCallback, useEffect, useRef, useState } from 'react';
import client from '../api/client';
import { getAvatarColor } from '../utils/avatar';

export default function MessageSearch({ room, onClose, onJumpTo }) {
  const [query, setQuery] = useState('');
  const [results, setResults] = useState([]);
  const [loading, setLoading] = useState(false);
  const [searched, setSearched] = useState(false);
  const inputRef = useRef(null);
  const debounceRef = useRef(null);

  useEffect(() => {
    inputRef.current?.focus();
  }, []);

  const doSearch = useCallback((q) => {
    if (!room || q.trim().length < 2) {
      setResults([]);
      setSearched(false);
      return;
    }
    setLoading(true);
    setSearched(true);
    client.get(`/rooms/${room.id}/messages/search`, { params: { q: q.trim(), limit: 20 } })
      .then(({ data }) => setResults(data || []))
      .catch(() => setResults([]))
      .finally(() => setLoading(false));
  }, [room]);

  const handleChange = (e) => {
    const val = e.target.value;
    setQuery(val);
    clearTimeout(debounceRef.current);
    debounceRef.current = setTimeout(() => doSearch(val), 350);
  };

  const handleKeyDown = (e) => {
    if (e.key === 'Escape') onClose();
  };

  return (
    <div className="search-panel">
      <div className="search-header">
        <div className="search-input-wrap">
          <svg className="search-icon" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <circle cx="11" cy="11" r="8" />
            <line x1="21" y1="21" x2="16.65" y2="16.65" />
          </svg>
          <input
            ref={inputRef}
            type="text"
            placeholder="Search messages..."
            value={query}
            onChange={handleChange}
            onKeyDown={handleKeyDown}
            className="search-input"
          />
        </div>
        <button className="search-close-btn" onClick={onClose}>
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <line x1="18" y1="6" x2="6" y2="18" />
            <line x1="6" y1="6" x2="18" y2="18" />
          </svg>
        </button>
      </div>

      <div className="search-results">
        {loading && <div className="search-status">Searching...</div>}
        {!loading && searched && results.length === 0 && (
          <div className="search-status">No messages found</div>
        )}
        {results.map((msg) => (
          <div key={msg.id} className="search-result-item" onClick={() => onJumpTo?.(msg.id)}>
            <div className="avatar avatar-xs" style={{ backgroundColor: getAvatarColor(msg.senderUsername) }}>
              {msg.senderUsername[0].toUpperCase()}
            </div>
            <div className="search-result-body">
              <div className="search-result-meta">
                <span className="search-result-sender">{msg.senderUsername}</span>
                <span className="search-result-time">
                  {msg.createdAt && new Date(msg.createdAt).toLocaleDateString([], { month: 'short', day: 'numeric' })}
                </span>
              </div>
              <div className="search-result-content">{msg.content}</div>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
