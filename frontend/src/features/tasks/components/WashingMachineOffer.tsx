import { WashingMachine } from 'lucide-react';
import type { Task } from '@/api/contract';
import { Button, Card, useToast } from '@/design-system';
import { page } from '@/app/layout/page';
import { useDevices, useSetDeviceState } from '@/features/devices';
import { errorMessage } from '@/lib/errors/messages';
import styles from './tasks.module.css';

/** FR-DEV-05: while Laundry's "Wash" step is the current one, offer to turn on the (simulated) washing machine. */
export function WashingMachineOffer({ task }: { task: Task }) {
  const current = task.steps.find((s) => s.status === 'PENDING');
  const washing = current?.title.trim().toLowerCase() === 'wash';
  return washing ? <Offer /> : null;
}

function Offer() {
  const toast = useToast();
  const devices = useDevices();
  const setState = useSetDeviceState();
  const machine = devices.data?.find((d) => d.type === 'WASHING_MACHINE' && !d.isOn);
  if (!machine) return null;
  return (
    <div style={{ marginTop: 'var(--space-4)' }}>
      <Card>
        <div className={page.spread}>
          <span className={styles.metaIcon}>
            <WashingMachine size={20} strokeWidth={1.75} aria-hidden />
            {machine.name} is off (simulated)
          </span>
          <Button
            variant="secondary"
            size="sm"
            write
            loading={setState.isPending}
            onClick={() =>
              setState.mutate(
                { id: machine.id, isOn: true },
                {
                  onSuccess: () => toast.show({ message: `${machine.name} turned on`, tone: 'success' }),
                  onError: (e) => toast.show({ message: errorMessage(e), tone: 'error' }),
                },
              )
            }
          >
            Turn on
          </Button>
        </div>
      </Card>
    </div>
  );
}
