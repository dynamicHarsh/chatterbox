import { useCallback, useEffect, useRef, useState } from 'react';
import MessageInput from '../components/MessageInput';
import MessageList from '../components/MessageList';
import MessageSearch from '../components/MessageSearch';
import OnlineUsers from '../components/OnlineUsers';
import RoomList from '../components/RoomList';
import { useAuth } from '../hooks/useAuth';
import { useWebSocket } from '../hooks/useWebSocket';
import { getAvatarColor } from '../utils/avatar';

export default function Chat() {
  const { token, username, logout } = useAuth();
  const { connected, subscribe, send, disconnect } = useWebSocket(token);
  const [selectedRoom, setSelectedRoom] = useState(null);
  const [newMessage, setNewMessage] = useState(null);
  const [presenceUpdate, setPresenceUpdate] = useState(null);
  const [readUpdate, setReadUpdate] = useState(null);
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [onlinePanelOpen, setOnlinePanelOpen] = useState(false);
  const [searchOpen, setSearchOpen] = useState(false);
  const [jumpToMessageId, setJumpToMessageId] = useState(null);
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

  const handleSelectRoom = useCallback((room) => {
    setSelectedRoom(room);
    setSidebarOpen(false);
  }, []);

  return (
    <div className="chat-page">
      {(sidebarOpen || onlinePanelOpen) && (
        <div
          className="mobile-backdrop"
          onClick={() => { setSidebarOpen(false); setOnlinePanelOpen(false); }}
        />
      )}

      <div className={`sidebar${sidebarOpen ? ' open' : ''}`}>
        <div className="sidebar-header">
          <div className="brand-icon">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#fff" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z" />
            </svg>
          </div>
          <h2>ChatterBox</h2>
          <button
            className="mobile-close-btn"
            onClick={() => setSidebarOpen(false)}
          >
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <line x1="18" y1="6" x2="6" y2="18" />
              <line x1="6" y1="6" x2="18" y2="18" />
            </svg>
          </button>
        </div>

        <RoomList selectedRoom={selectedRoom} onSelectRoom={handleSelectRoom} />

        <div className="sidebar-footer">
          <div className="avatar avatar-sm" style={{ backgroundColor: getAvatarColor(username) }}>
            {username[0].toUpperCase()}
          </div>
          <span className="sidebar-username">{username}</span>
          <button
            className="logout-icon-btn"
            onClick={() => { disconnect(); logout(); }}
            title="Logout"
          >
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4" />
              <polyline points="16 17 21 12 16 7" />
              <line x1="21" y1="12" x2="9" y2="12" />
            </svg>
          </button>
        </div>
      </div>

      <div className="chat-main">
        <div className="chat-header">
          <button
            className="mobile-toggle-btn sidebar-toggle"
            onClick={() => { setSidebarOpen(true); setOnlinePanelOpen(false); }}
          >
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <line x1="3" y1="6" x2="21" y2="6" />
              <line x1="3" y1="12" x2="21" y2="12" />
              <line x1="3" y1="18" x2="21" y2="18" />
            </svg>
          </button>

          {selectedRoom ? (
            <div className="chat-header-title">
              <span className="chat-header-hash">#</span>
              {selectedRoom.name}
              {connected && (
                <span className="connection-badge">
                  <span className="connection-dot" />
                  connected
                </span>
              )}
            </div>
          ) : (
            <div className="chat-header-title">ChatterBox</div>
          )}

          {selectedRoom && (
            <button
              className="mobile-toggle-btn search-toggle"
              onClick={() => setSearchOpen((v) => !v)}
              title="Search messages"
            >
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                <circle cx="11" cy="11" r="8" />
                <line x1="21" y1="21" x2="16.65" y2="16.65" />
              </svg>
            </button>
          )}

          <button
            className="mobile-toggle-btn online-toggle"
            onClick={() => { setOnlinePanelOpen(true); setSidebarOpen(false); }}
          >
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2" />
              <circle cx="9" cy="7" r="4" />
              <path d="M23 21v-2a4 4 0 0 0-3-3.87" />
              <path d="M16 3.13a4 4 0 0 1 0 7.75" />
            </svg>
          </button>
        </div>
        {searchOpen && selectedRoom && (
          <MessageSearch room={selectedRoom} onClose={() => setSearchOpen(false)} onJumpTo={(msgId) => { setJumpToMessageId(null); setTimeout(() => setJumpToMessageId(msgId), 0); setSearchOpen(false); }} />
        )}
        <MessageList room={selectedRoom} newMessage={newMessage} readUpdate={readUpdate} jumpToMessageId={jumpToMessageId} />
        <MessageInput onSend={handleSend} disabled={!selectedRoom} />
      </div>

      <OnlineUsers
        room={selectedRoom}
        presenceUpdate={presenceUpdate}
        open={onlinePanelOpen}
        onClose={() => setOnlinePanelOpen(false)}
      />
    </div>
  );
}
