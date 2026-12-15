import { useState, useEffect } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { User, Save, CheckCircle2 } from 'lucide-react';
import { PageHeader } from '@/components/shared/PageHeader';
import { authService } from '@/services/auth.service';
import { useAuth } from '@/context/AuthContext';

export default function ProfilePage() {
  const queryClient = useQueryClient();
  const { updateCurrentUser } = useAuth();
  const [name, setName] = useState('');
  const [successMessage, setSuccessMessage] = useState('');
  const [errorMessage, setErrorMessage] = useState('');

  const { data: user, isLoading } = useQuery({
    queryKey: ['me'],
    queryFn: () => authService.getCurrentUser(),
  });

  useEffect(() => {
    if (user) setName(user.name);
  }, [user]);

  const mutation = useMutation({
    mutationFn: async (newName: string) => {
      return authService.updateProfile({ name: newName });
    },
    onSuccess: (updatedUser) => {
      updateCurrentUser(updatedUser);
      queryClient.invalidateQueries({ queryKey: ['me'] });
      setSuccessMessage('Profile updated successfully');
      setErrorMessage('');
      setTimeout(() => setSuccessMessage(''), 3000);
    },
    onError: (err: any) => {
      setErrorMessage(err.response?.data?.message || err.message || 'Failed to update profile');
      setSuccessMessage('');
    }
  });

  return (
    <div className="p-6 space-y-6">
      <PageHeader title="My Profile" subtitle="Manage your personal information" icon={<User size={22} />} />
      <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-5 max-w-2xl">
        {isLoading ? <p>Loading...</p> : (
          <form onSubmit={(e) => { e.preventDefault(); mutation.mutate(name); }} className="space-y-4">
            {successMessage && (
              <div className="flex items-center gap-2 p-3 rounded bg-emerald-500/10 border border-emerald-500/30 text-emerald-400 text-sm">
                <CheckCircle2 size={16} /> {successMessage}
              </div>
            )}
            {errorMessage && (
              <div className="p-3 rounded bg-error/10 border border-error/20 text-error text-sm">
                {errorMessage}
              </div>
            )}
            <div>
              <label className="block text-sm font-medium text-on-surface mb-1">Email (Read Only)</label>
              <input type="email" value={user?.email || ''} readOnly className="w-full bg-surface-container-highest border border-outline-variant/10 rounded-lg px-3 py-2 text-on-surface-variant cursor-not-allowed" />
            </div>
            <div>
              <label className="block text-sm font-medium text-on-surface mb-1">Role (Read Only)</label>
              <input type="text" value={user?.role || ''} readOnly className="w-full bg-surface-container-highest border border-outline-variant/10 rounded-lg px-3 py-2 text-on-surface-variant cursor-not-allowed uppercase" />
            </div>
            <div>
              <label className="block text-sm font-medium text-on-surface mb-1">Full Name</label>
              <input type="text" value={name} onChange={e => setName(e.target.value)} className="w-full bg-surface-container-high border border-outline-variant/30 rounded-lg px-3 py-2 text-on-surface focus:border-primary focus:outline-none transition-colors" />
            </div>
            <button type="submit" disabled={mutation.isPending} className="flex items-center gap-2 px-4 py-2 bg-primary hover:bg-primary/90 text-white text-sm font-bold rounded-lg transition-all shadow-sm">
              <Save size={15} /> Save Changes
            </button>
          </form>
        )}
      </div>
    </div>
  );
}