import { useCallback, useEffect, useRef, useState } from 'react';
import MessageInput from '../components/MessageInput';
import MessageList from '../components/MessageList';
import OnlineUsers from '../components/OnlineUsers';
import RoomList from '../components/RoomList';
import { useAuth } from '../hooks/useAuth';
import { useWebSocket } from '../hooks/useWebSocket';

export default function Chat() {
  const { token, username, logout } = useAuth();
  const { connected, subscribe, send, disconnect } = useWebSocket(token);
  const [selectedRoom, setSelectedRoom] = useState(null);
  const [newMessage, setNewMessage] = useState(null);
  const [presenceUpdate, setPresenceUpdate] = useState(null);
  const [readUpdate, setReadUpdate] = useState(null);
  const subsRef = useRef([]);

  useEffect(() => {
    subsRef.current.forEach((sub) => sub?.unsubscribe?.());
    subsRef.current = [];

    if (!selectedRoom || !connected) return;

    const msgSub = subscribe(`/topic/room.${selectedRoom.id}`, (msg) => {
      setNewMessage(msg);
    });
    const presSub = subscribe(`/topic/room.${selectedRoom.id}.presence`, (update) => {
      setPresenceUpdate(update);
    });
    const readSub = subscribe(`/topic/room.${selectedRoom.id}.read`, (update) => {
      setReadUpdate(update);
    });

    subsRef.current = [msgSub, presSub, readSub];

    return () => {
      subsRef.current.forEach((sub) => sub?.unsubscribe?.());
      subsRef.current = [];
    };
  }, [selectedRoom, connected, subscribe]);

  const handleSend = useCallback(
    (content) => {
      if (!selectedRoom) return;
      send('/app/chat.send', { roomId: selectedRoom.id, content });
    },
    [selectedRoom, send]
  );

  return (
    <div className="chat-page">
      <div className="sidebar">
        <div className="sidebar-header">
          <h2>ChatterBox</h2>
          <button className="logout-btn" onClick={() => { disconnect(); logout(); }}>
            Logout ({username})
          </button>
        </div>
        <RoomList selectedRoom={selectedRoom} onSelectRoom={setSelectedRoom} />
      </div>

      <div className="chat-main">
        <div className="chat-header">
          {selectedRoom ? `# ${selectedRoom.name}` : 'ChatterBox'}
          {connected && selectedRoom && (
            <span style={{ fontSize: 12, color: 'var(--success)', marginLeft: 8 }}>
              connected
            </span>
          )}
        </div>
        <MessageList room={selectedRoom} newMessage={newMessage} readUpdate={readUpdate} />
        <MessageInput onSend={handleSend} disabled={!selectedRoom} />
      </div>

      <OnlineUsers room={selectedRoom} presenceUpdate={presenceUpdate} />
    </div>
  );
}
