import { useState, useRef, useEffect, useCallback, useMemo } from 'react';
import { motion } from 'framer-motion';
import { Brain, Send, Sparkles, ChevronRight, Clock, Bookmark, BookmarkCheck, Check, Download } from 'lucide-react';
import { cn } from '@/lib/utils';
import { format } from 'date-fns';

import { chatService, ChatSessionSummaryResponse } from '@/services/chat.service';
import { ChatMessage } from '@/types/common.types';

const SAVED_SESSIONS_STORAGE_KEY = 'sentinelai_saved_sessions';

const loadSavedSessionIds = (): string[] => {
  try {
    const raw = localStorage.getItem(SAVED_SESSIONS_STORAGE_KEY);
    return raw ? JSON.parse(raw) : [];
  } catch {
    return [];
  }
};

const suggestions = [
  { icon: '🔍', title: 'Threat Analysis', prompt: 'Analyze the current threat landscape and top risks for this week' },
  { icon: '🛡️', title: 'Security Posture', prompt: 'What is our current security posture score and key improvement areas?' },
  { icon: '⚠️', title: 'Critical Vulnerabilities', prompt: 'List all critical vulnerabilities that need immediate attention' },
  { icon: '📋', title: 'Compliance Status', prompt: 'Summarize our compliance status across all frameworks' },
  { icon: '📊', title: 'Risk Report', prompt: 'Generate an executive risk summary for this quarter' },
  { icon: '🔧', title: 'Remediation Plan', prompt: 'Create a 30-day remediation roadmap for top security gaps' },
];



function renderContent(content: string) {
  return content.split('\n').map((line, i) => {
    if (line.startsWith('**') && line.endsWith('**')) {
      return <p key={i} className="font-bold text-on-surface mt-2">{line.slice(2, -2)}</p>;
    }
    if (line.startsWith('• ')) {
      return (
        <p key={i} className="text-[13px] text-on-surface flex gap-2 my-0.5">
          <span className="text-primary mt-0.5 flex-shrink-0">•</span>
          <span dangerouslySetInnerHTML={{ __html: line.slice(2).replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>') }} />
        </p>
      );
    }
    if (line.match(/^\d+\./)) {
      return <p key={i} className="text-[13px] text-on-surface my-0.5">{line}</p>;
    }
    if (line === '') return <div key={i} className="h-2" />;
    return (
      <p key={i} className="text-[13px] text-on-surface leading-relaxed"
        dangerouslySetInnerHTML={{ __html: line.replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>') }} />
    );
  });
}

export default function AIAssistantPage() {
  const [messages, setMessages] = useState<ChatMessage[]>([
    {
      id: '0',
      role: 'assistant',
      content: `Welcome to Sentinel AI Copilot\n\nI'm your enterprise security intelligence assistant. I can help you:\n\n• Analyze threats and security incidents\n• Assess risks and compliance gaps\n• Generate executive reports and summaries\n• Prioritize vulnerabilities and remediation tasks\n• Monitor your security posture in real-time\n\nWhat would you like to explore today?`,
      timestamp: new Date().toISOString(),
    },
  ]);
  const [input, setInput] = useState('');
  const [isThinking, setIsThinking] = useState(false);
  const [sessionId, setSessionId] = useState<string | null>(null);
  const [recentSessions, setRecentSessions] = useState<ChatSessionSummaryResponse[]>([]);
  const [savedSessionIds, setSavedSessionIds] = useState<string[]>(loadSavedSessionIds);
  const [offlineSessions, setOfflineSessions] = useState<Array<{ id: string; title: string; messages: ChatMessage[]; timestamp: string }>>(() => {
    try {
      return JSON.parse(localStorage.getItem('sentinelai_offline_sessions') || '[]');
    } catch {
      return [];
    }
  });
  const [isSaved, setIsSaved] = useState(false);
  const [saveFeedback, setSaveFeedback] = useState<string | null>(null);
  const messagesEndRef = useRef<HTMLDivElement>(null);

  // Sync isSaved state with currently selected sessionId
  useEffect(() => {
    if (sessionId) {
      setIsSaved(savedSessionIds.includes(sessionId) || offlineSessions.some(os => os.id === sessionId));
    } else {
      setIsSaved(false);
    }
  }, [sessionId, savedSessionIds, offlineSessions]);

  const fetchRecentSessions = useCallback(async () => {
    try {
      const sessions = await chatService.listSessions();
      setRecentSessions(sessions);
    } catch (e) {
      console.warn('Could not fetch recent sessions:', e);
    }
  }, []);

  useEffect(() => {
    fetchRecentSessions();
  }, [fetchRecentSessions]);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, isThinking]);

  const handleSelectSession = async (id: string) => {
    if (isThinking || id === sessionId) return;

    // Check if it's an offline session
    const offlineMatch = offlineSessions.find(os => os.id === id);
    if (offlineMatch) {
      setSessionId(offlineMatch.id);
      setMessages(offlineMatch.messages);
      setIsSaved(true);
      return;
    }

    try {
      setIsThinking(true);
      const session = await chatService.getSession(id);
      setSessionId(session.id);
      setMessages(session.messages);
    } catch (e) {
      console.error('Failed to load session:', e);
    } finally {
      setIsThinking(false);
    }
  };

  const handleNewChat = () => {
    setSessionId(null);
    setIsSaved(false);
    setMessages([
      {
        id: '0',
        role: 'assistant',
        content: `Welcome to Sentinel AI Copilot\n\nI'm your enterprise security intelligence assistant. I can help you:\n\n• Analyze threats and security incidents\n• Assess risks and compliance gaps\n• Generate executive reports and summaries\n• Prioritize vulnerabilities and remediation tasks\n• Monitor your security posture in real-time\n\nWhat would you like to explore today?`,
        timestamp: new Date().toISOString(),
      },
    ]);
    fetchRecentSessions();
  };

  const handleSaveSession = () => {
    if (messages.length <= 1) {
      setSaveFeedback('Start chatting to save');
      setTimeout(() => setSaveFeedback(null), 2500);
      return;
    }

    if (!sessionId) {
      try {
        const localSaved = JSON.parse(localStorage.getItem('sentinelai_offline_sessions') || '[]');
        const newLocalSession = {
          id: `saved-${Date.now()}`,
          title: messages[1]?.content?.slice(0, 36) || 'Saved Security Session',
          messages,
          timestamp: new Date().toISOString(),
        };
        const nextOffline = [newLocalSession, ...localSaved.filter((s: any) => s.id !== newLocalSession.id)].slice(0, 15);
        localStorage.setItem('sentinelai_offline_sessions', JSON.stringify(nextOffline));
        setOfflineSessions(nextOffline);
        setSessionId(newLocalSession.id);
        setIsSaved(true);
        setSaveFeedback('Session saved successfully!');
        setTimeout(() => setSaveFeedback(null), 3000);
      } catch (err) {
        console.error('Failed to save session locally', err);
      }
      return;
    }

    const isAlreadySaved = savedSessionIds.includes(sessionId) || offlineSessions.some(os => os.id === sessionId);
    let next: string[];
    if (isAlreadySaved) {
      next = savedSessionIds.filter((id) => id !== sessionId);
      setIsSaved(false);
      setSaveFeedback('Bookmark removed');
    } else {
      next = [...savedSessionIds, sessionId];
      setIsSaved(true);
      setSaveFeedback('Session saved successfully!');
    }
    setSavedSessionIds(next);
    localStorage.setItem(SAVED_SESSIONS_STORAGE_KEY, JSON.stringify(next));
    setTimeout(() => setSaveFeedback(null), 2500);
    fetchRecentSessions();
  };

  const handleExportTranscript = () => {
    if (messages.length <= 1) return;
    const transcript = messages
      .map((m) => `[${format(new Date(m.timestamp), 'yyyy-MM-dd HH:mm:ss')}] ${m.role.toUpperCase()}:\n${m.content}\n`)
      .join('\n---\n\n');
    const blob = new Blob([`# SentinelAI Copilot Transcript\n\n${transcript}`], { type: 'text/markdown' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `SentinelAI_Chat_${sessionId || 'session'}_${format(new Date(), 'yyyyMMdd_HHmm')}.md`;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
  };

  const sortedSessions = useMemo(() => {
    const offlineSummaries: ChatSessionSummaryResponse[] = offlineSessions.map(os => ({
      id: os.id,
      title: os.title,
      updatedAt: os.timestamp,
    }));
    const allSessions = [...offlineSummaries, ...recentSessions];
    const uniqueSessions = allSessions.filter((s, idx, self) => idx === self.findIndex(t => t.id === s.id));
    const saved = uniqueSessions.filter((s) => savedSessionIds.includes(s.id) || s.id.startsWith('saved-'));
    const others = uniqueSessions.filter((s) => !savedSessionIds.includes(s.id) && !s.id.startsWith('saved-'));
    return [...saved, ...others];
  }, [recentSessions, savedSessionIds, offlineSessions]);

  const sendMessage = async (content: string) => {
    if (!content.trim() || isThinking) return;
    const userMsg: ChatMessage = { id: Date.now().toString(), role: 'user', content, timestamp: new Date().toISOString() };
    setMessages((p) => [...p, userMsg]);
    setInput('');
    setIsThinking(true);
    
    try {
      let response;
      if (sessionId) {
        response = await chatService.sendMessage(sessionId, content);
      } else {
        response = await chatService.startSession(content);
        setSessionId(response.id);
      }
      
      setMessages(response.messages);
      fetchRecentSessions();
    } catch (error) {
      console.error('Error sending message:', error);
      const errorMsg: ChatMessage = {
        id: (Date.now() + 1).toString(),
        role: 'assistant',
        content: 'An unexpected error occurred while communicating with the AI provider.',
        timestamp: new Date().toISOString(),
      };
      setMessages((p) => [...p, errorMsg]);
    } finally {
      setIsThinking(false);
    }
  };

  return (
    <div className="flex h-[calc(100vh-10rem)] gap-6 p-6">
      {/* Left: Chat */}
      <div className="flex-1 flex flex-col bg-surface-container border border-outline-variant/20 rounded-2xl overflow-hidden">
        {/* Chat Header */}
        <div className="p-5 border-b border-outline-variant/20 flex items-center gap-3 bg-primary-container/5">
          <div className="w-10 h-10 rounded-xl bg-primary-container flex items-center justify-center shadow-glow-primary">
            <Brain size={20} className="text-white" />
          </div>
          <div>
            <h2 className="font-bold text-on-surface">Sentinel AI Copilot</h2>
            <div className="flex items-center gap-2">
              <span className="w-1.5 h-1.5 rounded-full bg-tertiary animate-pulse" />
              <span className="text-[11px] text-tertiary">Neural analysis active · GPT-4 powered</span>
            </div>
          </div>
          <div className="ml-auto flex items-center gap-2">
            {saveFeedback && (
              <span className="text-[11px] text-tertiary bg-tertiary/10 border border-tertiary/20 px-2 py-0.5 rounded font-medium">
                {saveFeedback}
              </span>
            )}
            <button
              onClick={handleExportTranscript}
              disabled={messages.length <= 1}
              title="Export chat transcript as Markdown"
              className="text-[11px] text-on-surface-variant hover:text-primary hover:bg-surface-container-high border border-outline-variant/30 px-2.5 py-1 rounded-lg flex items-center gap-1 transition-all disabled:opacity-40 disabled:cursor-not-allowed"
            >
              <Download size={13} /> Export
            </button>
            <button
              onClick={handleNewChat}
              className="text-[11px] bg-primary/10 hover:bg-primary/20 text-primary border border-primary/20 px-2.5 py-1 rounded-lg flex items-center gap-1 transition-all"
            >
              + New Chat
            </button>
            <button
              onClick={handleSaveSession}
              title={isSaved ? "Session saved to bookmarks" : "Save this session"}
              className={cn(
                "text-[11px] px-2.5 py-1 rounded-lg flex items-center gap-1.5 transition-colors border cursor-pointer",
                isSaved
                  ? "bg-tertiary/15 text-tertiary border-tertiary/30 font-semibold"
                  : "text-on-surface-variant hover:text-primary hover:bg-surface-container-high border-outline-variant/30"
              )}
            >
              {isSaved ? <BookmarkCheck size={13} className="text-tertiary" /> : <Bookmark size={13} />}
              {isSaved ? "Saved" : "Save Session"}
            </button>
          </div>
        </div>

        {/* Messages */}
        <div className="flex-1 overflow-y-auto p-6 space-y-6">
          {messages.map((msg) => (
            <motion.div
              key={msg.id}
              initial={{ opacity: 0, y: 8 }}
              animate={{ opacity: 1, y: 0 }}
              className={cn('flex gap-3', msg.role === 'user' ? 'justify-end' : 'justify-start')}
            >
              {msg.role === 'assistant' && (
                <div className="w-8 h-8 rounded-full bg-primary-container flex items-center justify-center flex-shrink-0 mt-1">
                  <Brain size={14} className="text-white" />
                </div>
              )}
              <div className={cn(
                'max-w-2xl rounded-2xl p-4',
                msg.role === 'user'
                  ? 'bg-primary/20 border border-primary/30 text-primary rounded-tr-sm'
                  : 'bg-surface-container-high border border-outline-variant/20 text-on-surface rounded-tl-sm'
              )}>
                {msg.role === 'assistant'
                  ? <div className="space-y-1">{renderContent(msg.content)}</div>
                  : <p className="text-[14px]">{msg.content}</p>
                }
                <p className="text-[10px] text-on-surface-variant/50 mt-2 text-right font-mono">
                  {format(new Date(msg.timestamp), 'HH:mm')}
                </p>
              </div>
            </motion.div>
          ))}
          {isThinking && (
            <div className="flex gap-3">
              <div className="w-8 h-8 rounded-full bg-primary-container flex items-center justify-center">
                <Brain size={14} className="text-white" />
              </div>
              <div className="bg-surface-container-high border border-outline-variant/20 rounded-2xl rounded-tl-sm p-4 flex items-center gap-2">
                {[0, 150, 300].map((d) => (
                  <span key={d} className="w-2 h-2 bg-primary rounded-full animate-bounce" style={{ animationDelay: `${d}ms` }} />
                ))}
              </div>
            </div>
          )}
          <div ref={messagesEndRef} />
        </div>

        {/* Input */}
        <div className="p-4 border-t border-outline-variant/20 bg-surface-container-low/50">
          <div className="flex items-end gap-3">
            <div className="flex-1 relative">
              <textarea
                value={input}
                onChange={(e) => setInput(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' && !e.shiftKey) {
                    e.preventDefault();
                    sendMessage(input);
                  }
                }}
                placeholder="Ask anything about your security posture..."
                rows={1}
                className="w-full bg-surface-container border border-outline-variant/40 rounded-xl px-4 py-3 text-sm resize-none focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary text-on-surface placeholder:text-on-surface-variant/50 max-h-32"
              />
            </div>
            <button
              onClick={() => sendMessage(input)}
              disabled={!input.trim() || isThinking}
              className="w-10 h-10 bg-primary-container hover:brightness-110 disabled:opacity-50 text-white rounded-xl flex items-center justify-center transition-all active:scale-95 flex-shrink-0"
            >
              <Send size={16} />
            </button>
          </div>
          <p className="text-[10px] text-on-surface-variant/50 mt-2 text-center">
            AI may provide inaccurate data. Always verify critical security decisions.
          </p>
        </div>
      </div>

      {/* Right: Suggestions + History */}
      <div className="w-72 flex flex-col gap-4 flex-shrink-0">
        <div className="bg-surface-container border border-outline-variant/20 rounded-2xl p-4">
          <h3 className="text-[13px] font-bold text-on-surface mb-3 flex items-center gap-2">
            <Sparkles size={14} className="text-primary" /> Quick Prompts
          </h3>
          <div className="space-y-2">
            {suggestions.map((s) => (
              <button
                key={s.title}
                onClick={() => sendMessage(s.prompt)}
                className="w-full text-left flex items-center gap-3 p-3 bg-surface-container-high/50 hover:bg-surface-container-highest border border-outline-variant/20 hover:border-primary/30 rounded-xl transition-all group"
              >
                <span className="text-xl flex-shrink-0">{s.icon}</span>
                <div className="flex-1 min-w-0">
                  <p className="text-[12px] font-bold text-on-surface">{s.title}</p>
                  <p className="text-[10px] text-on-surface-variant truncate">{s.prompt.slice(0, 35)}...</p>
                </div>
                <ChevronRight size={12} className="ml-auto text-on-surface-variant group-hover:text-primary transition-colors flex-shrink-0" />
              </button>
            ))}
          </div>
        </div>
        <div className="bg-surface-container border border-outline-variant/20 rounded-2xl p-4 flex-1 overflow-hidden flex flex-col">
          <h3 className="text-[13px] font-bold text-on-surface mb-3 flex items-center gap-2">
            <Clock size={14} className="text-on-surface-variant" /> Recent Sessions
          </h3>
          <div className="space-y-1.5 overflow-y-auto flex-1 pr-1">
            {sortedSessions.length > 0 ? (
              sortedSessions.map((s) => {
                const isBookmarked = savedSessionIds.includes(s.id) || s.id.startsWith('saved-');
                return (
                  <button
                    key={s.id}
                    onClick={() => handleSelectSession(s.id)}
                    className={cn(
                      "w-full text-left p-2.5 text-[12px] rounded-lg transition-all truncate flex items-center justify-between group",
                      s.id === sessionId
                        ? "bg-primary/15 text-primary font-medium border border-primary/30"
                        : "text-on-surface-variant hover:text-primary hover:bg-surface-container-high"
                    )}
                  >
                    <span className="truncate flex-1">{s.title || "Untitled Session"}</span>
                    {isBookmarked && (
                      <Bookmark size={11} className="text-tertiary fill-tertiary shrink-0 ml-1.5" />
                    )}
                  </button>
                );
              })
            ) : (
              <p className="text-[11px] text-on-surface-variant/50 italic p-2">
                No previous sessions found.
              </p>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
