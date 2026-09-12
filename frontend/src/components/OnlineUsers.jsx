import { useEffect, useState } from 'react';
import client from '../api/client';
import { getAvatarColor } from '../utils/avatar';

export default function OnlineUsers({ room, presenceUpdate, open, onClose }) {
  const [users, setUsers] = useState([]);

  useEffect(() => {
    if (!room) {
      setUsers([]);
      return;
    }
    let cancelled = false;

    client
      .get(`/rooms/${room.id}/online`)
      .then(({ data }) => {
        if (!cancelled) setUsers(data || []);
      })
      .catch(() => {
        if (!cancelled) setUsers([]);
      });

    return () => { cancelled = true; };
  }, [room]);

  useEffect(() => {
    if (!presenceUpdate || !room) return;
    const { username, status } = presenceUpdate;
    if (!username) return;

    if (status === 'ONLINE') {
      setUsers((prev) => prev.includes(username) ? prev : [...prev, username]);
    } else if (status === 'OFFLINE') {
      setUsers((prev) => prev.filter((u) => u !== username));
    }
  }, [presenceUpdate, room]);

  return (
    <div className={`online-panel${open ? ' open' : ''}`}>
      <div className="online-panel-header">
        Online{users.length > 0 ? ` (${users.length})` : ''}
        <button className="mobile-close-btn online-close" onClick={onClose}>
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
            <line x1="18" y1="6" x2="6" y2="18" />
            <line x1="6" y1="6" x2="18" y2="18" />
          </svg>
        </button>
      </div>
      <div className="online-panel-list">
        {users.length === 0 && <div className="empty-state">No one online</div>}
        {users.map((user) => (
          <div key={user} className="online-user">
            <div className="online-avatar-wrap">
              <div className="avatar avatar-sm" style={{ backgroundColor: getAvatarColor(user) }}>
                {user[0].toUpperCase()}
              </div>
              <span className="online-dot" />
            </div>
            <span className="online-username">{user}</span>
          </div>
        ))}
      </div>
    </div>
  );
}
