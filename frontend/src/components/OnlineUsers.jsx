import { useEffect, useState } from 'react';
import client from '../api/client';

export default function OnlineUsers({ room, presenceUpdate }) {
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
    <div className="online-panel">
      <h3>Online{users.length > 0 ? ` (${users.length})` : ''}</h3>
      {users.length === 0 && <div className="empty-state">No one online</div>}
      {users.map((user) => (
        <div key={user} className="online-user">
          <span className="online-dot" />
          <span>{user}</span>
        </div>
      ))}
    </div>
  );
}
