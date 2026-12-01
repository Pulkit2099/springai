'use client';

import React, { useState, useEffect, FormEvent } from 'react';
import Link from 'next/link';
import { Save, Upload, Plus, Trash2, ArrowLeft } from 'lucide-react';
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

const defaultProfile: Profile = {
  name: '',
  title: '',
  image: '/persona/main.jpg',
  bio: '',
  experience: [],
  journey: [],
  skills: [],
  projects: [],
  followUpQuestions: [],
};

export default function AdminForm() {
  const [profile, setProfile] = useState<Profile>(defaultProfile);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [imageFile, setImageFile] = useState<File | null>(null);
  const [imagePreview, setImagePreview] = useState<string | null>(null);
  const [message, setMessage] = useState<{ type: 'success' | 'error'; text: string } | null>(null);
  const [skillInput, setSkillInput] = useState('');
  const [techInputs, setTechInputs] = useState<Record<number, string>>({});

  useEffect(() => {
    fetch(api('/profile'))
      .then((res) => res.json())
      .then((data) => {
        setProfile(data);
        setImagePreview(data.image);
      })
      .catch(() => setMessage({ type: 'error', text: 'Failed to load profile' }))
      .finally(() => setLoading(false));
  }, []);

  const updateField = <K extends keyof Profile>(key: K, value: Profile[K]) => {
    setProfile((prev) => ({ ...prev, [key]: value }));
  };

  const addItem = <T,>(field: keyof Profile, item: T) => {
    setProfile((prev) => {
      const arr = [...(prev[field] as Array<T>), item];
      return { ...prev, [field]: arr };
    });
  };

  const removeItem = <T,>(field: keyof Profile, index: number) => {
    setProfile((prev) => {
      const arr = [...(prev[field] as Array<T>)];
      arr.splice(index, 1);
      return { ...prev, [field]: arr };
    });
  };

  const updateItem = <T,>(field: keyof Profile, index: number, value: T) => {
    setProfile((prev) => {
      const arr = [...(prev[field] as Array<T>)];
      arr[index] = value;
      return { ...prev, [field]: arr };
    });
  };

  const handleImageChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setImageFile(file);
    const reader = new FileReader();
    reader.onload = () => setImagePreview(reader.result as string);
    reader.readAsDataURL(file);
  };

  const addSkill = () => {
    if (!skillInput.trim()) return;
    updateField('skills', [...profile.skills, skillInput.trim()]);
    setSkillInput('');
  };

  const removeSkill = (index: number) => {
    const arr = [...profile.skills];
    arr.splice(index, 1);
    updateField('skills', arr);
  };

  const addTech = (projectIndex: number) => {
    const value = techInputs[projectIndex]?.trim();
    if (!value) return;
    const project = { ...profile.projects[projectIndex] };
    project.tech = [...project.tech, value];
    updateItem('projects', projectIndex, project);
    setTechInputs((prev) => ({ ...prev, [projectIndex]: '' }));
  };

  const removeTech = (projectIndex: number, techIndex: number) => {
    const project = { ...profile.projects[projectIndex] };
    project.tech = project.tech.filter((_, i) => i !== techIndex);
    updateItem('projects', projectIndex, project);
  };

  const handleSave = async (e: FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setMessage(null);

    try {
      const updatedProfile = { ...profile };

      if (imageFile) {
        const formData = new FormData();
        formData.append('image', imageFile);
        const imgRes = await fetch(api('/profile/upload'), {
          method: 'POST',
          body: formData,
        });
        if (imgRes.ok) {
          const imgData = await imgRes.json();
          updatedProfile.image = imgData.image;
          setProfile(updatedProfile);
        }
      }

      const res = await fetch(api('/profile'), {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(updatedProfile),
      });

      if (res.ok) {
        setMessage({ type: 'success', text: 'Profile saved successfully!' });
      } else {
        setMessage({ type: 'error', text: 'Failed to save profile' });
      }
    } catch {
      setMessage({ type: 'error', text: 'An error occurred while saving' });
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-background">
        <div className="text-muted-foreground animate-pulse">Loading...</div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-background">
      <header className="sticky top-0 z-10 border-b border-border bg-card/80 backdrop-blur-sm">
        <div className="max-w-4xl mx-auto px-4 py-3 flex items-center gap-3">
          <Link
            href="/"
            className="p-2 rounded-lg text-muted-foreground hover:text-foreground hover:bg-accent transition-colors"
          >
            <ArrowLeft size={18} />
          </Link>
          <h1 className="text-lg font-semibold text-foreground">Edit Profile</h1>
        </div>
      </header>

      <form onSubmit={handleSave} className="max-w-4xl mx-auto p-4 space-y-8 pb-24">
        {message && (
          <div
            className={`p-3 rounded-lg text-sm ${
              message.type === 'success'
                ? 'bg-green-500/10 text-green-600 dark:text-green-400 border border-green-500/20'
                : 'bg-red-500/10 text-red-600 dark:text-red-400 border border-red-500/20'
            }`}
          >
            {message.text}
          </div>
        )}

        {/* Basic Info */}
        <section className="space-y-4">
          <h2 className="text-sm font-semibold text-muted-foreground uppercase tracking-wider">Basic Info</h2>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-foreground mb-1">Name</label>
              <input
                type="text"
                value={profile.name}
                onChange={(e) => updateField('name', e.target.value)}
                className="w-full rounded-lg border border-border bg-card px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-foreground mb-1">Title</label>
              <input
                type="text"
                value={profile.title}
                onChange={(e) => updateField('title', e.target.value)}
                className="w-full rounded-lg border border-border bg-card px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
              />
            </div>
          </div>

          <div>
            <label className="block text-sm font-medium text-foreground mb-1">Bio</label>
            <textarea
              value={profile.bio}
              onChange={(e) => updateField('bio', e.target.value)}
              rows={3}
              className="w-full rounded-lg border border-border bg-card px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
            />
          </div>

          <div>
            <label className="block text-sm font-medium text-foreground mb-1">Persona Image</label>
            <div className="flex items-center gap-4">
              {imagePreview && (
                <div className="w-20 h-20 rounded-xl overflow-hidden border border-border bg-card">
                  {/* eslint-disable-next-line @next/next/no-img-element */}
                  <img src={imagePreview} alt="Preview" className="w-full h-full object-cover" />
                </div>
              )}
              <label className="flex items-center gap-2 px-4 py-2 rounded-lg border border-border bg-card text-sm text-foreground cursor-pointer hover:bg-accent transition-colors">
                <Upload size={16} />
                Upload Image
                <input type="file" accept="image/*" onChange={handleImageChange} className="hidden" />
              </label>
            </div>
          </div>
        </section>

        {/* Experience */}
        <section className="space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-semibold text-muted-foreground uppercase tracking-wider">Experience</h2>
            <button
              type="button"
              onClick={() => addItem('experience', { role: '', company: '', duration: '', description: '' })}
              className="flex items-center gap-1 text-xs text-primary hover:text-primary/80 transition-colors"
            >
              <Plus size={14} /> Add
            </button>
          </div>
          {profile.experience.map((exp, i) => (
            <div key={i} className="p-4 rounded-xl border border-border bg-card space-y-3 relative">
              <button
                type="button"
                onClick={() => removeItem('experience', i)}
                className="absolute top-3 right-3 p-1 text-muted-foreground hover:text-red-500 transition-colors"
              >
                <Trash2 size={14} />
              </button>
              <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
                <input
                  type="text"
                  placeholder="Role"
                  value={exp.role}
                  onChange={(e) => {
                    const updated = [...profile.experience];
                    updated[i] = { ...updated[i], role: e.target.value };
                    updateField('experience', updated);
                  }}
                  className="rounded-lg border border-border bg-background px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
                />
                <input
                  type="text"
                  placeholder="Company"
                  value={exp.company}
                  onChange={(e) => {
                    const updated = [...profile.experience];
                    updated[i] = { ...updated[i], company: e.target.value };
                    updateField('experience', updated);
                  }}
                  className="rounded-lg border border-border bg-background px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
                />
                <input
                  type="text"
                  placeholder="Duration (e.g. 2022 - Present)"
                  value={exp.duration}
                  onChange={(e) => {
                    const updated = [...profile.experience];
                    updated[i] = { ...updated[i], duration: e.target.value };
                    updateField('experience', updated);
                  }}
                  className="rounded-lg border border-border bg-background px-3 py-2 pr-8 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
                />
              </div>
              <textarea
                placeholder="Description"
                value={exp.description}
                onChange={(e) => {
                  const updated = [...profile.experience];
                  updated[i] = { ...updated[i], description: e.target.value };
                  updateField('experience', updated);
                }}
                rows={2}
                className="w-full rounded-lg border border-border bg-background px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
              />
            </div>
          ))}
        </section>

        {/* Journey */}
        <section className="space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-semibold text-muted-foreground uppercase tracking-wider">Journey</h2>
            <button
              type="button"
              onClick={() => addItem('journey', { year: '', milestone: '' })}
              className="flex items-center gap-1 text-xs text-primary hover:text-primary/80 transition-colors"
            >
              <Plus size={14} /> Add
            </button>
          </div>
          {profile.journey.map((j, i) => (
            <div key={i} className="flex items-center gap-3 p-3 rounded-xl border border-border bg-card relative">
              <button
                type="button"
                onClick={() => removeItem('journey', i)}
                className="absolute top-2 right-2 p-1 text-muted-foreground hover:text-red-500 transition-colors"
              >
                <Trash2 size={14} />
              </button>
              <input
                type="text"
                placeholder="Year"
                value={j.year}
                onChange={(e) => {
                  const updated = [...profile.journey];
                  updated[i] = { ...updated[i], year: e.target.value };
                  updateField('journey', updated);
                }}
                className="w-24 rounded-lg border border-border bg-background px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
              />
              <input
                type="text"
                placeholder="Milestone"
                value={j.milestone}
                onChange={(e) => {
                  const updated = [...profile.journey];
                  updated[i] = { ...updated[i], milestone: e.target.value };
                  updateField('journey', updated);
                }}
                className="flex-1 rounded-lg border border-border bg-background px-3 py-2 pr-8 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
              />
            </div>
          ))}
        </section>

        {/* Skills */}
        <section className="space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-semibold text-muted-foreground uppercase tracking-wider">Skills</h2>
          </div>
          <div className="flex flex-wrap gap-2">
            {profile.skills.map((skill, i) => (
              <span
                key={i}
                className="inline-flex items-center gap-1 px-3 py-1 rounded-full border border-border bg-card text-sm text-foreground"
              >
                {skill}
                <button
                  type="button"
                  onClick={() => removeSkill(i)}
                  className="text-muted-foreground hover:text-red-500 transition-colors"
                >
                  <Trash2 size={12} />
                </button>
              </span>
            ))}
          </div>
          <div className="flex gap-2">
            <input
              type="text"
              placeholder="Add a skill..."
              value={skillInput}
              onChange={(e) => setSkillInput(e.target.value)}
              onKeyDown={(e) => e.key === 'Enter' && (e.preventDefault(), addSkill())}
              className="flex-1 rounded-lg border border-border bg-card px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
            />
            <button
              type="button"
              onClick={addSkill}
              className="px-4 py-2 rounded-lg bg-primary text-primary-foreground text-sm hover:opacity-90 transition-opacity"
            >
              Add
            </button>
          </div>
        </section>

        {/* Projects */}
        <section className="space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-semibold text-muted-foreground uppercase tracking-wider">Projects</h2>
            <button
              type="button"
              onClick={() => addItem('projects', { name: '', description: '', tech: [] })}
              className="flex items-center gap-1 text-xs text-primary hover:text-primary/80 transition-colors"
            >
              <Plus size={14} /> Add
            </button>
          </div>
          {profile.projects.map((project, i) => (
            <div key={i} className="p-4 rounded-xl border border-border bg-card space-y-3 relative">
              <button
                type="button"
                onClick={() => removeItem('projects', i)}
                className="absolute top-3 right-3 p-1 text-muted-foreground hover:text-red-500 transition-colors"
              >
                <Trash2 size={14} />
              </button>
              <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                <input
                  type="text"
                  placeholder="Project name"
                  value={project.name}
                  onChange={(e) => {
                    const updated = [...profile.projects];
                    updated[i] = { ...updated[i], name: e.target.value };
                    updateField('projects', updated);
                  }}
                  className="rounded-lg border border-border bg-background px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
                />
              </div>
              <textarea
                placeholder="Description"
                value={project.description}
                onChange={(e) => {
                  const updated = [...profile.projects];
                  updated[i] = { ...updated[i], description: e.target.value };
                  updateField('projects', updated);
                }}
                rows={2}
                className="w-full rounded-lg border border-border bg-background px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
              />
              <div>
                <label className="block text-xs text-muted-foreground mb-1">Technologies</label>
                <div className="flex flex-wrap gap-1.5 mb-2">
                  {project.tech.map((t, ti) => (
                    <span
                      key={ti}
                      className="inline-flex items-center gap-1 px-2 py-0.5 rounded-md bg-muted text-xs text-foreground"
                    >
                      {t}
                      <button
                        type="button"
                        onClick={() => removeTech(i, ti)}
                        className="text-muted-foreground hover:text-red-500"
                      >
                        <Trash2 size={10} />
                      </button>
                    </span>
                  ))}
                </div>
                <div className="flex gap-2">
                  <input
                    type="text"
                    placeholder="Add tech..."
                    value={techInputs[i] || ''}
                    onChange={(e) => setTechInputs((prev) => ({ ...prev, [i]: e.target.value }))}
                    onKeyDown={(e) => e.key === 'Enter' && (e.preventDefault(), addTech(i))}
                    className="flex-1 rounded-lg border border-border bg-background px-3 py-1.5 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
                  />
                  <button
                    type="button"
                    onClick={() => addTech(i)}
                    className="px-3 py-1.5 rounded-lg bg-muted text-sm text-foreground hover:bg-accent transition-colors"
                  >
                    Add
                  </button>
                </div>
              </div>
            </div>
          ))}
        </section>

        {/* Follow-Up Questions */}
        <section className="space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-semibold text-muted-foreground uppercase tracking-wider">Follow-Up Questions</h2>
            <button
              type="button"
              onClick={() => updateField('followUpQuestions', [...profile.followUpQuestions, ''])}
              className="flex items-center gap-1 text-xs text-primary hover:text-primary/80 transition-colors"
            >
              <Plus size={14} /> Add
            </button>
          </div>
          {profile.followUpQuestions.map((q, i) => (
            <div key={i} className="flex items-center gap-2">
              <input
                type="text"
                placeholder="Follow-up question"
                value={q}
                onChange={(e) => {
                  const updated = [...profile.followUpQuestions];
                  updated[i] = e.target.value;
                  updateField('followUpQuestions', updated);
                }}
                className="flex-1 rounded-lg border border-border bg-card px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
              />
              <button
                type="button"
                onClick={() => {
                  const updated = profile.followUpQuestions.filter((_, idx) => idx !== i);
                  updateField('followUpQuestions', updated);
                }}
                className="p-2 text-muted-foreground hover:text-red-500 transition-colors"
              >
                <Trash2 size={14} />
              </button>
            </div>
          ))}
        </section>

        {/* Save Button */}
        <div className="fixed bottom-0 left-0 right-0 border-t border-border bg-card/80 backdrop-blur-sm p-4">
          <div className="max-w-4xl mx-auto">
            <button
              type="submit"
              disabled={saving}
              className="flex items-center justify-center gap-2 w-full py-3 rounded-xl bg-primary text-primary-foreground font-medium hover:opacity-90 transition-opacity disabled:opacity-60"
            >
              <Save size={18} />
              {saving ? 'Saving...' : 'Save Profile'}
            </button>
          </div>
        </div>
      </form>
    </div>
  );
}
