'use client';

import React, { useEffect, useState, useRef, FormEvent } from 'react';
import { useChat } from '@ai-sdk/react';
import { DefaultChatTransport } from 'ai';
import AvatarPanel from './avatar-panel';
import Message from './message';
import ChatInput from './chat-input';
import SuggestionChips from './suggestion-chips';
import TypingIndicator from './typing-indicator';
import { Settings } from 'lucide-react';
import { api } from '../lib/api';

interface Profile {
  name: string;
  title: string;
  image: string;
  bio: string;
  experience: Array<{ role: string; company: string; duration: string; description: string }>;
  journey: Array<{ year: string; milestone: string }>;
  skills: string[];
  projects: Array<{ name: string; description: string; tech: string[] }>;
  followUpQuestions: string[];
}

export default function ChatInterface() {
  const [profile, setProfile] = useState<Profile | null>(null);
  const [input, setInput] = useState('');
  const [askedQuestions, setAskedQuestions] = useState<Set<string>>(new Set());
  const [suggestions, setSuggestions] = useState<string[]>([]);
  const messagesEndRef = useRef<HTMLDivElement>(null);
  const chatContainerRef = useRef<HTMLDivElement>(null);

  // Streaming chat lives in Spring Boot now (POST /api/chat, AI SDK UI message stream)
  const {
    messages,
    sendMessage,
    status,
    stop,
    error,
  } = useChat({
    transport: new DefaultChatTransport({ api: api('/chat') }),
  });

  const isLoading = status === 'submitted' || status === 'streaming';

  useEffect(() => {
    fetch(api('/profile'))
      .then((res) => res.json())
      .then((data) => {
        setProfile(data);
        const initial = data.followUpQuestions?.slice(0, 3) || [];
        setSuggestions(initial);
      })
      .catch(console.error);
  }, []);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  // After AI response completes, update suggestions
  useEffect(() => {
    if (status === 'ready' && profile && messages.length > 0) {
      const unasked = profile.followUpQuestions.filter((q) => !askedQuestions.has(q));
      setSuggestions(unasked.slice(0, 3));
    }
  }, [status, profile, messages, askedQuestions]);

  const handleInputChange = (value: string) => {
    setInput(value);
  };

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault();
    if (!input.trim() || isLoading) return;
    setSuggestions([]);
    const text = input.trim();
    setInput('');
    sendMessage({ text });
  };

  const handleSuggestionClick = (question: string) => {
    setAskedQuestions((prev) => new Set(prev).add(question));
    setSuggestions([]);
    sendMessage({ text: question });
  };

  return (
    <div className="flex flex-col md:flex-row h-dvh bg-background">
      {profile && (
        <AvatarPanel
          name={profile.name}
          title={profile.title}
          bio={profile.bio}
          image={profile.image}
        />
      )}

      <div className="flex-1 flex flex-col min-w-0">
        <div className="hidden md:flex justify-end px-4 pt-3">
          <a
            href="/admin"
            className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs text-muted-foreground hover:text-foreground hover:bg-accent transition-colors"
          >
            <Settings size={14} />
            Edit Profile
          </a>
        </div>

        <div
          ref={chatContainerRef}
          className="flex-1 overflow-y-auto px-4 py-4 md:py-6"
        >
          <div className="max-w-3xl mx-auto space-y-4">
            {messages.length === 0 && profile && (
              <div className="flex flex-col items-center justify-center text-center py-16 px-4">
                <div className="w-20 h-20 rounded-full bg-gradient-to-br from-primary/20 to-primary/5 flex items-center justify-center mb-4">
                  <span className="text-3xl font-bold text-primary/60">
                    {profile.name.charAt(0)}
                  </span>
                </div>
                <h2 className="text-xl font-semibold text-foreground mb-2">
                  Ask {profile.name} anything
                </h2>
                <p className="text-sm text-muted-foreground max-w-md">
                  Ask about my experience, skills, projects, or anything you&apos;d like to know.
                </p>
              </div>
            )}

            {error && (
              <div className="p-3 rounded-lg bg-red-500/10 border border-red-500/20 text-sm text-red-600 dark:text-red-400">
                An error occurred. Please try again.
              </div>
            )}

            {messages.map((msg, i) => {
              const textContent = msg.parts
                ?.filter((p) => p.type === 'text')
                .map((p) => (p as { text?: string }).text || '')
                .join('') || '';
              return (
                <Message
                  key={msg.id || i}
                  role={msg.role as 'user' | 'assistant'}
                  content={textContent}
                />
              );
            })}

            {isLoading && (
              <TypingIndicator />
            )}

            <div ref={messagesEndRef} />
          </div>
        </div>

        <div className="border-t border-border bg-card/50 backdrop-blur-sm">
          <div className="max-w-3xl mx-auto p-4 space-y-3">
            {suggestions.length > 0 && !isLoading && (
              <SuggestionChips
                questions={suggestions}
                onSelect={handleSuggestionClick}
              />
            )}

            <ChatInput
              input={input}
              isLoading={isLoading}
              onInputChange={handleInputChange}
              onSubmit={handleSubmit}
              onStop={stop}
            />

            <p className="text-center text-[10px] text-muted-foreground">
              AI responses are generated based on profile data and may include web search results.
            </p>
          </div>
        </div>
      </div>
    </div>
  );
}
