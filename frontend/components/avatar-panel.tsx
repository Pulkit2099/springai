'use client';

import Image from 'next/image';
import { Settings } from 'lucide-react';
import ThemeToggle from './theme-toggle';

interface AvatarPanelProps {
  name: string;
  title: string;
  bio: string;
  image: string;
}

export default function AvatarPanel({ name, title, bio, image }: AvatarPanelProps) {
  return (
    <>
      {/* Desktop sidebar */}
      <aside className="hidden md:flex flex-col items-center justify-center w-80 min-h-full p-8 border-r border-border bg-card sticky top-0">
        <div className="flex flex-col items-center text-center space-y-4">
          <div className="relative w-40 h-40 rounded-2xl overflow-hidden shadow-lg ring-2 ring-primary/10">
            <Image
              src={image}
              alt={name}
              fill
              className="object-cover"
              priority
              sizes="(max-width: 768px) 0px, 160px"
            />
          </div>
          <div>
            <h1 className="text-2xl font-bold text-foreground">{name}</h1>
            <p className="text-sm text-muted-foreground mt-1">{title}</p>
          </div>
          <p className="text-sm text-muted-foreground leading-relaxed max-w-xs">
            {bio}
          </p>
        </div>
        <div className="absolute bottom-6 right-6">
          <ThemeToggle />
        </div>
      </aside>

      {/* Mobile top banner */}
      <div className="md:hidden flex shrink-0 items-center gap-3 p-4 border-b border-border bg-card">
        <div className="relative w-12 h-12 rounded-xl overflow-hidden flex-shrink-0 ring-2 ring-primary/10">
          <Image
            src={image}
            alt={name}
            fill
            className="object-cover"
            priority
            sizes="48px"
          />
        </div>
        <div className="flex-1 min-w-0">
          <h1 className="font-semibold text-foreground truncate">{name}</h1>
          <p className="text-xs text-muted-foreground truncate">{title}</p>
        </div>
        <a
          href="/admin"
          aria-label="Edit profile"
          className="p-2 rounded-lg text-muted-foreground hover:text-foreground hover:bg-accent transition-colors"
        >
          <Settings size={18} />
        </a>
        <ThemeToggle />
      </div>
    </>
  );
}
