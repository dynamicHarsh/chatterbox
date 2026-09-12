import { useEffect, useRef, useState } from 'react';
import client from '../api/client';

export default function RoomList({ selectedRoom, onSelectRoom }) {
  const [rooms, setRooms] = useState([]);
  const [discoverRooms, setDiscoverRooms] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showCreate, setShowCreate] = useState(false);
  const [showDiscover, setShowDiscover] = useState(false);
  const [newRoomName, setNewRoomName] = useState('');
  const [userQuery, setUserQuery] = useState('');
  const [userResults, setUserResults] = useState([]);
  const [selectedMembers, setSelectedMembers] = useState([]);
  const searchTimer = useRef(null);

  const fetchRooms = () => {
    client
      .get('/rooms')
      .then(({ data }) => setRooms(data))
      .catch(() => setRooms([]))
      .finally(() => setLoading(false));
  };

  const fetchDiscoverRooms = () => {
    client
      .get('/rooms/discover')
      .then(({ data }) => setDiscoverRooms(data))
      .catch(() => setDiscoverRooms([]));
  };

  useEffect(() => { fetchRooms(); }, []);

  useEffect(() => {
    if (showDiscover) fetchDiscoverRooms();
  }, [showDiscover]);

  const handleUserSearch = (q) => {
    setUserQuery(q);
    clearTimeout(searchTimer.current);
    if (q.trim().length < 2) {
      setUserResults([]);
      return;
    }
    searchTimer.current = setTimeout(() => {
      client
        .get(`/users/search?q=${encodeURIComponent(q.trim())}`)
        .then(({ data }) => {
          const alreadySelected = new Set(selectedMembers.map((m) => m.id));
          setUserResults(data.filter((u) => !alreadySelected.has(u.id)));
        })
        .catch(() => setUserResults([]));
    }, 300);
  };

  const addMember = (user) => {
    setSelectedMembers((prev) => [...prev, user]);
    setUserResults((prev) => prev.filter((u) => u.id !== user.id));
    setUserQuery('');
  };

  const removeMember = (userId) => {
    setSelectedMembers((prev) => prev.filter((m) => m.id !== userId));
  };

  const handleCreate = (e) => {
    e.preventDefault();
    if (!newRoomName.trim()) return;
    client
      .post('/rooms', {
        name: newRoomName.trim(),
        type: 'GROUP',
        memberIds: selectedMembers.map((m) => m.id),
      })
      .then(({ data }) => {
        setRooms((prev) => [...prev, data]);
        setNewRoomName('');
        setSelectedMembers([]);
        setUserQuery('');
        setUserResults([]);
        setShowCreate(false);
        onSelectRoom(data);
      })
      .catch(() => {});
  };

  const handleJoin = (room) => {
    client
      .post(`/rooms/${room.id}/join`)
      .then(({ data }) => {
        setRooms((prev) => [...prev, data]);
        setDiscoverRooms((prev) => prev.filter((r) => r.id !== room.id));
        onSelectRoom(data);
      })
      .catch(() => {});
  };

  if (loading) {
    return <div className="room-list"><div className="empty-state">Loading rooms...</div></div>;
  }

  return (
    <div className="room-list">
      <div style={{ display: 'flex', gap: 6, marginBottom: 8 }}>
        <button className="create-room-btn" onClick={() => { setShowCreate(!showCreate); setShowDiscover(false); }}>
          + New
        </button>
        <button className="create-room-btn" onClick={() => { setShowDiscover(!showDiscover); setShowCreate(false); }}>
          Discover
        </button>
      </div>
      {showCreate && (
        <form className="create-room-form" onSubmit={handleCreate}>
          <input
            type="text"
            placeholder="Room name"
            value={newRoomName}
            onChange={(e) => setNewRoomName(e.target.value)}
            autoFocus
          />
          <div style={{ position: 'relative', marginTop: 6 }}>
            <input
              type="text"
              placeholder="Add members..."
              value={userQuery}
              onChange={(e) => handleUserSearch(e.target.value)}
            />
            {userResults.length > 0 && (
              <div className="user-search-dropdown">
                {userResults.map((u) => (
                  <div key={u.id} className="user-search-item" onClick={() => addMember(u)}>
                    {u.username}
                  </div>
                ))}
              </div>
            )}
          </div>
          {selectedMembers.length > 0 && (
            <div className="selected-members">
              {selectedMembers.map((m) => (
                <span key={m.id} className="member-chip">
                  {m.username}
                  <span className="member-chip-remove" onClick={() => removeMember(m.id)}>&times;</span>
                </span>
              ))}
            </div>
          )}
          <button type="submit">Create</button>
        </form>
      )}
      {showDiscover && (
        <div style={{ marginBottom: 8 }}>
          {discoverRooms.length === 0 && <div className="empty-state">No rooms to join</div>}
          {discoverRooms.map((room) => (
            <div key={room.id} className="room-item" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <span># {room.name}</span>
              <button
                onClick={() => handleJoin(room)}
                style={{ fontSize: 12, padding: '2px 8px', cursor: 'pointer' }}
              >
                Join
              </button>
            </div>
          ))}
        </div>
      )}
      {rooms.length === 0 && !showDiscover && <div className="empty-state">No rooms yet</div>}
      {rooms.map((room) => (
        <div
          key={room.id}
          className={`room-item${selectedRoom?.id === room.id ? ' active' : ''}`}
          onClick={() => onSelectRoom(room)}
        >
          # {room.name}
        </div>
      ))}
    </div>
  );
}
