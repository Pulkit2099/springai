'use client';

interface SuggestionChipsProps {
  questions: string[];
  onSelect: (question: string) => void;
}

export default function SuggestionChips({ questions, onSelect }: SuggestionChipsProps) {
  if (questions.length === 0) return null;

  return (
    <div className="flex flex-wrap gap-2">
      {questions.map((q, i) => (
        <button
          key={i}
          onClick={() => onSelect(q)}
          className="text-xs px-3 py-1.5 rounded-full border border-border bg-card text-muted-foreground hover:text-foreground hover:border-primary/30 hover:bg-accent transition-all duration-200"
        >
          {q}
        </button>
      ))}
    </div>
  );
}
