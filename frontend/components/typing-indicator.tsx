export default function TypingIndicator() {
  return (
    <div className="flex items-center gap-2 px-4 py-3">
      <div className="flex items-center gap-1">
        <span className="w-2 h-2 rounded-full bg-primary/60 animate-pulse-dot" />
        <span className="w-2 h-2 rounded-full bg-primary/60 animate-pulse-dot" style={{ animationDelay: '0.2s' }} />
        <span className="w-2 h-2 rounded-full bg-primary/60 animate-pulse-dot" style={{ animationDelay: '0.4s' }} />
      </div>
      <span className="text-xs text-muted-foreground">Thinking...</span>
    </div>
  );
}
