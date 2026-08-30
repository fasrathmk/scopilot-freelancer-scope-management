import { useEffect, useState } from 'react'
import { getFreelancer, updateFreelancer } from '../api/freelancer'
import PageHeader, { SectionTitle } from '../components/PageHeader'
import LoadingState from '../components/LoadingState'
import EmptyState from '../components/EmptyState'
import { useToast } from '../components/Toast'

export default function Settings() {
  const toast = useToast()
  const [form, setForm] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    getFreelancer()
      .then((data) =>
        setForm({
          name: data.name,
          email: data.email,
          availableHoursPerWeek: data.availableHoursPerWeek,
          skills: data.skills.map((skill) => ({ skillName: skill.skillName, level: skill.level })),
        }),
      )
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false))
  }, [])

  function updateSkill(index, field, value) {
    setForm((current) => {
      const skills = [...current.skills]
      skills[index] = { ...skills[index], [field]: value }
      return { ...current, skills }
    })
  }

  function addSkill() {
    setForm((current) => ({
      ...current,
      skills: [...current.skills, { skillName: '', level: 'INTERMEDIATE' }],
    }))
    toast.show('Skill added.', 'success')
  }

  function removeSkill(index) {
    setForm((current) => ({
      ...current,
      skills: current.skills.filter((_, skillIndex) => skillIndex !== index),
    }))
  }

  async function onSave(event) {
    event.preventDefault()
    const emptySkill = form.skills.some((skill) => !skill.skillName.trim())
    if (emptySkill) {
      toast.show('Skill name cannot be empty.', 'error')
      return
    }
    setSaving(true)
    try {
      await updateFreelancer({
        ...form,
        availableHoursPerWeek: Number(form.availableHoursPerWeek),
        skills: form.skills.map((skill) => ({ ...skill, skillName: skill.skillName.trim() })),
      })
      toast.show('Profile updated.', 'success')
    } catch (err) {
      toast.show(err.message, 'error')
    } finally {
      setSaving(false)
    }
  }

  if (loading) return <LoadingState label="Loading settings…" />
  if (error || !form) return <EmptyState title="Unable to load settings" description={error} />

  return (
    <div>
      <PageHeader title="Settings" description="Your hours, skills, and profile are used by the Digital Twin." />
      <form onSubmit={onSave} className="card max-w-2xl space-y-4">
        <div>
          <label className="label">Name</label>
          <input className="input" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required />
        </div>
        <div>
          <label className="label">Email</label>
          <input className="input" type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required />
        </div>
        <div>
          <label className="label">Available hours per week</label>
          <input
            className="input"
            type="number"
            min="1"
            value={form.availableHoursPerWeek}
            onChange={(e) => setForm({ ...form, availableHoursPerWeek: e.target.value })}
            required
          />
        </div>
        <div>
          <div className="flex items-center justify-between">
            <SectionTitle>Skills</SectionTitle>
            <button type="button" className="btn-secondary" onClick={addSkill}>
              + Add Skill
            </button>
          </div>
          {form.skills.length === 0 ? (
            <EmptyState
              title="No skills added yet."
              action={
                <button type="button" className="btn-primary" onClick={addSkill}>
                  Add Skill
                </button>
              }
            />
          ) : (
            <div className="mt-3 space-y-3">
              {form.skills.map((skill, index) => (
                <div key={`skill-${index}`} className="grid gap-3 sm:grid-cols-[1fr_160px_auto]">
                  <input
                    className="input"
                    placeholder="Skill name"
                    value={skill.skillName}
                    onChange={(e) => updateSkill(index, 'skillName', e.target.value)}
                  />
                  <select className="input" value={skill.level} onChange={(e) => updateSkill(index, 'level', e.target.value)}>
                    <option value="BEGINNER">Beginner</option>
                    <option value="INTERMEDIATE">Intermediate</option>
                    <option value="ADVANCED">Advanced</option>
                  </select>
                  <button type="button" className="btn-secondary" onClick={() => removeSkill(index)}>
                    Remove
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>
        <button type="submit" className="btn-primary" disabled={saving}>
          {saving ? 'Saving…' : 'Save profile'}
        </button>
      </form>
    </div>
  )
}
