import { useCallback, useEffect, useRef, useState } from 'react';
import client from '../api/client';
import { useAuth } from '../hooks/useAuth';

export default function MessageList({ room, newMessage, readUpdate }) {
  const [messages, setMessages] = useState([]);
  const [readReceipts, setReadReceipts] = useState({});
  const bottomRef = useRef(null);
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
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  if (!room) {
    return <div className="no-room-selected">Select a room to start chatting</div>;
  }

  const isReadByOthers = (msgId) => {
    const myId = String(userId);
    return Object.entries(readReceipts).some(
      ([uid, lastRead]) => uid !== myId && lastRead >= msgId
    );
  };

  return (
    <div className="message-area">
      {messages.length === 0 && (
        <div className="empty-state" style={{ textAlign: 'center', marginTop: 'auto', marginBottom: 'auto' }}>
          No messages yet. Say something!
        </div>
      )}
      {messages.map((msg, i) => {
        const isOwn = msg.senderUsername === username || msg.sender === username;
        return (
          <div key={msg.id || i} className={`message${isOwn ? ' own' : ''}`}>
            {!isOwn && <div className="sender">{msg.senderUsername || msg.sender}</div>}
            <div>{msg.content}</div>
            <div className="time">
              {msg.createdAt && new Date(msg.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
              {isOwn && msg.id && (
                <span className={`read-ticks${isReadByOthers(msg.id) ? ' read' : ''}`}>
                  {isReadByOthers(msg.id) ? ' ✓✓' : ' ✓'}
                </span>
              )}
            </div>
          </div>
        );
      })}
      <div ref={bottomRef} />
    </div>
  );
}
