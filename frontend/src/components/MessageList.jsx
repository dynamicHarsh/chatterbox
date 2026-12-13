import { useCallback, useEffect, useRef, useState } from 'react';
import client from '../api/client';
import { useAuth } from '../hooks/useAuth';
import { getAvatarColor } from '../utils/avatar';

export default function MessageList({ room, newMessage, readUpdate, jumpToMessageId }) {
  const [messages, setMessages] = useState([]);
  const [readReceipts, setReadReceipts] = useState({});
  const [highlightId, setHighlightId] = useState(null);
  const bottomRef = useRef(null);
  const areaRef = useRef(null);
  const { username, userId } = useAuth();

  const fetchReceipts = useCallback(() => {
    if (!room) return;
    client.get(`/rooms/${room.id}/read-receipts`)
      .then(({ data }) => setReadReceipts(data || {}))
      .catch(() => {});
  }, [room]);

  const markLatestRead = useCallback((msgs) => {
    if (!room || !msgs || msgs.length === 0) return;
    let maxOtherId = null;
    for (let i = msgs.length - 1; i >= 0; i--) {
      const m = msgs[i];
      const isOwn = m.senderUsername === username || m.sender === username;
      if (!isOwn && m.id) {
        maxOtherId = m.id;
        break;
      }
    }
    if (maxOtherId) {
      client.post(`/rooms/${room.id}/read`, { messageId: maxOtherId })
        .then(() => fetchReceipts())
        .catch(() => {});
    }
  }, [room, username, fetchReceipts]);

  useEffect(() => {
    if (!room) return;
    let cancelled = false;

    client.get(`/rooms/${room.id}/messages`)
      .then(({ data }) => {
        if (cancelled) return;
        const msgs = data.messages || data || [];
        const ordered = msgs.reverse ? [...msgs].reverse() : msgs;
        setMessages(ordered);
        markLatestRead(ordered);
      })
      .catch(() => { if (!cancelled) setMessages([]); });

    fetchReceipts();
    return () => { cancelled = true; };
  }, [room, fetchReceipts, markLatestRead]);

  useEffect(() => {
    if (!newMessage) return;
    setMessages((prev) => {
      const updated = [...prev, newMessage];
      markLatestRead(updated);
      return updated;
    });
    setTimeout(fetchReceipts, 500);
  }, [newMessage, markLatestRead, fetchReceipts]);

  useEffect(() => {
    if (readUpdate) {
      setReadReceipts((prev) => ({
        ...prev,
        [String(readUpdate.userId)]: readUpdate.lastReadMessageId,
      }));
    }
  }, [readUpdate]);

  useEffect(() => {
    if (!jumpToMessageId || !room) return;

    const tryScroll = () => {
      const el = areaRef.current?.querySelector(`[data-msg-id="${jumpToMessageId}"]`);
      if (el) {
        el.scrollIntoView({ behavior: 'smooth', block: 'center' });
        setHighlightId(jumpToMessageId);
        setTimeout(() => setHighlightId(null), 2000);
      }
    };

    const existing = messages.find((m) => m.id === jumpToMessageId);
    if (existing) {
      setTimeout(tryScroll, 50);
    } else {
      client.get(`/rooms/${room.id}/messages/context`, { params: { messageId: jumpToMessageId, around: 25 } })
        .then(({ data }) => {
          setMessages(data || []);
          setTimeout(tryScroll, 100);
        })
        .catch(() => {});
    }
  }, [jumpToMessageId, room]);

  useEffect(() => {
    if (jumpToMessageId) return;
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, jumpToMessageId]);

  if (!room) {
    return (
      <div className="no-room-selected">
        <div className="no-room-icon">
          <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round">
            <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z" />
          </svg>
        </div>
        Select a room to start chatting
      </div>
    );
  }

  const isReadByOthers = (msgId) => {
    const myId = String(userId);
    return Object.entries(readReceipts).some(
      ([uid, lastRead]) => uid !== myId && lastRead >= msgId
    );
  };

  return (
    <div className="message-area" ref={areaRef}>
      {messages.length === 0 && (
        <div className="empty-state-messages">
          <svg width="40" height="40" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.2" strokeLinecap="round" strokeLinejoin="round">
            <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z" />
          </svg>
          <p>No messages yet. Say something!</p>
        </div>
      )}
      {messages.map((msg, i) => {
        const sender = msg.senderUsername || msg.sender;
        const isOwn = sender === username;
        return (
          <div key={msg.id || i} data-msg-id={msg.id} className={`message-row${isOwn ? ' own' : ''}${highlightId === msg.id ? ' highlight' : ''}`}>
            {!isOwn && (
              <div className="avatar avatar-sm" style={{ backgroundColor: getAvatarColor(sender) }}>
                {sender[0].toUpperCase()}
              </div>
            )}
            <div className="message-bubble">
              {!isOwn && <div className="message-sender">{sender}</div>}
              <div className="message-content">
                <span className="message-text-wrap">{msg.content}</span>
                <span className="message-meta">
                  {msg.createdAt && new Date(msg.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                  {isOwn && msg.id && (
                    <span className={`read-ticks${isReadByOthers(msg.id) ? ' read' : ''}`}>
                      {isReadByOthers(msg.id) ? ' ✓✓' : ' ✓'}
                    </span>
                  )}
                </span>
              </div>
            </div>
          </div>
        );
      })}
      <div ref={bottomRef} />
    </div>
  );
}
