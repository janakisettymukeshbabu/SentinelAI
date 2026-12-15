import { useState, useRef, useEffect } from 'react';

import { Brain, Send, X, Minimize2, Maximize2 } from 'lucide-react';
import { cn } from '@/lib/utils';
import { ChatMessage } from '@/types/common.types';
import { chatService } from '@/services/chat.service';
import { Button } from '@/components/shared/Button';
const initialMessages: ChatMessage[] = [
  {
    id: '1',
    role: 'assistant',
    content: "Hello! I've analyzed today's security telemetry. I noticed a 12% increase in failed authentication attempts across your North European cluster. Should I provide a detailed risk assessment?",
    timestamp: new Date(Date.now() - 5 * 60 * 1000).toISOString(),
  },
];

const quickPrompts = [
  'Summarize today\'s threats',
  'What are my top risks?',
  'Compliance status?',
  'Patch recommendations',
];

interface AIInsightPanelProps {
  onClose?: () => void;
}

export function AIInsightPanel({ onClose }: AIInsightPanelProps = {}) {
  const [messages, setMessages] = useState<ChatMessage[]>(initialMessages);
  const [input, setInput] = useState('');
  const [isThinking, setIsThinking] = useState(false);
  const [minimized, setMinimized] = useState(false);
  const [sessionId, setSessionId] = useState<string | null>(null);
  const messagesEndRef = useRef<HTMLDivElement>(null);

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  };

  useEffect(() => {
    scrollToBottom();
  }, [messages, isThinking]);

  const sendMessage = async (content: string) => {
    if (!content.trim() || isThinking) return;

    const userMsg: ChatMessage = {
      id: Date.now().toString(),
      role: 'user',
      content,
      timestamp: new Date().toISOString(),
    };

    setMessages((prev) => [...prev, userMsg]);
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
      
      // The backend returns the full message history
      setMessages(response.messages);
    } catch (error) {
      console.error('Error sending message:', error);
      // Fallback message if API fails
      const errorMsg: ChatMessage = {
        id: (Date.now() + 1).toString(),
        role: 'assistant',
        content: 'Sorry, I encountered an error while processing your request. Please ensure the backend AI service is running and properly configured.',
        timestamp: new Date().toISOString(),
      };
      setMessages((prev) => [...prev, errorMsg]);
    } finally {
      setIsThinking(false);
    }
  };

  return (
    <div className='flex flex-col h-full'>
      {/* Header */}
      <div className='p-4 border-b border-outline-variant/30 flex items-center justify-between bg-primary-container/5'>
        <div className='flex items-center gap-2'>
          <div className='w-8 h-8 rounded-full bg-primary-container flex items-center justify-center'>
            <Brain size={16} className='text-white' />
          </div>
          <div>
            <h3 className='text-sm font-bold text-on-surface'>Sentinel AI Copilot</h3>
            <div className='flex items-center gap-1'>
              <span className='w-1.5 h-1.5 rounded-full bg-tertiary animate-pulse' />
              <span className='text-[10px] text-tertiary font-mono'>Active</span>
            </div>
          </div>
        </div>
        {onClose ? (
          <Button
            type='button'
            variant='ghost'
            size='icon'
            onClick={onClose}
            aria-label='Close AI Copilot'
            className='w-7 h-7'
          >
            <X size={16} aria-hidden='true' />
          </Button>
        ) : (
          <Button
            type='button'
            variant='ghost'
            size='icon'
            onClick={() => setMinimized(!minimized)}
            aria-label={minimized ? 'Maximize AI Copilot' : 'Minimize AI Copilot'}
            className='w-7 h-7'
          >
            {minimized ? <Maximize2 size={13} aria-hidden='true' /> : <Minimize2 size={13} aria-hidden='true' />}
          </Button>
        )}
      </div>

      {!minimized && (
        <>
          {/* Messages */}
          <div className='flex-1 overflow-y-auto p-4 space-y-4 no-scrollbar'>
            {messages.map((msg) => (
              <div key={msg.id} className={cn('flex', msg.role === 'user' ? 'justify-end' : 'justify-start')}>
                <div
                  className={cn(
                    'max-w-[90%] rounded-xl p-3 text-[13px] leading-relaxed',
                    msg.role === 'user'
                      ? 'bg-primary/20 border border-primary/30 text-primary'
                      : 'bg-surface-container border border-outline-variant/20 text-on-surface'
                  )}
                >
                  {msg.content}
                </div>
              </div>
            ))}
            {isThinking && (
              <div className='flex items-center gap-2 p-3 bg-surface-container rounded-xl border border-outline-variant/20 w-fit'>
                <span className='w-2 h-2 bg-primary rounded-full animate-bounce' style={{ animationDelay: '0ms' }} />
                <span className='w-2 h-2 bg-primary rounded-full animate-bounce' style={{ animationDelay: '150ms' }} />
                <span className='w-2 h-2 bg-primary rounded-full animate-bounce' style={{ animationDelay: '300ms' }} />
              </div>
            )}
            <div ref={messagesEndRef} />
          </div>

          {/* Quick Prompts */}
          <div className='px-4 pb-2 flex gap-2 flex-wrap'>
            {quickPrompts.map((prompt) => (
              <Button
                key={prompt}
                type='button'
                variant='outline'
                size='sm'
                onClick={() => sendMessage(prompt)}
                className='h-7 rounded-full px-2.5 text-xs font-medium text-on-surface-variant hover:text-primary'
              >
                {prompt}
              </Button>
            ))}
          </div>

          {/* Input */}
          <div className='p-4 border-t border-outline-variant/20'>
            <div className='relative'>
              <input
                type='text'
                value={input}
                onChange={(e) => setInput(e.target.value)}
                onKeyDown={(e) => e.key === 'Enter' && sendMessage(input)}
                placeholder='Ask Sentinel AI...'
                aria-label='Ask Sentinel AI'
                className='w-full bg-surface-container border border-outline-variant/40 rounded-lg pl-3 pr-10 py-2.5 text-sm focus:outline-none focus:ring-1 focus:ring-primary focus:border-primary text-on-surface placeholder:text-on-surface-variant/50'
              />
              <Button
                type='button'
                variant='ghost'
                size='icon'
                onClick={() => sendMessage(input)}
                disabled={!input.trim() || isThinking}
                aria-label='Send message'
                className='absolute right-1 top-1/2 -translate-y-1/2 h-8 w-8 text-primary hover:text-primary/80'
              >
                <Send size={16} aria-hidden='true' />
              </Button>
            </div>
            <p className='text-[10px] text-on-surface-variant/50 text-center mt-2'>AI may provide inaccurate data. Verify critical alerts.</p>
          </div>
        </>
      )}
    </div>
  );
}
