import { useEffect, useRef, useState } from 'react';
import type { Device, DeviceType } from '@/api/contract';
import { Button, SelectField, Sheet, TextField, useToast } from '@/design-system';
import { isApiError } from '@/lib/errors/ApiError';
import { errorMessage } from '@/lib/errors/messages';
import { DEVICE_TYPE_LABELS } from '@/lib/format/labels';
import { useAddDevice, useUpdateDevice } from '../api/queries';
import styles from './devices.module.css';

/** Add or rename a simulated device (US-80). Rooms are free text with suggestions from existing devices. */
export function DeviceFormSheet({ open, onOpenChange, device, rooms }: { open: boolean; onOpenChange: (o: boolean) => void; device?: Device | null; rooms: string[] }) {
  const toast = useToast();
  const add = useAddDevice();
  const update = useUpdateDevice();
  const [name, setName] = useState('');
  const [type, setType] = useState<DeviceType>('LIGHT');
  const [room, setRoom] = useState('');
  const [errors, setErrors] = useState<{ name?: string; room?: string }>({});
  const [dirty, setDirty] = useState(false);

  const wasOpen = useRef(false);

  // Fill the form when it opens, not when devices refresh behind it.
  useEffect(() => {
    const justOpened = open && !wasOpen.current;
    wasOpen.current = open;
    if (!justOpened) return;
    setName(device?.name ?? '');
    setType(device?.type ?? 'LIGHT');
    setRoom(device?.room ?? rooms[0] ?? '');
    setErrors({});
    setDirty(false);
  }, [open, device, rooms]);

  const save = async () => {
    const next: typeof errors = {};
    if (!name.trim()) next.name = 'Enter a device name';
    else if (name.trim().length > 40) next.name = 'Keep the name under 40 characters';
    if (!room.trim()) next.room = 'Enter a room';
    else if (room.trim().length > 40) next.room = 'Keep the room under 40 characters';
    setErrors(next);
    if (Object.keys(next).length) return;
    try {
      if (device) await update.mutateAsync({ id: device.id, name: name.trim(), room: room.trim() });
      else await add.mutateAsync({ name: name.trim(), type, room: room.trim() });
      toast.show({ message: device ? 'Device updated' : 'Device added', tone: 'success' });
      onOpenChange(false);
    } catch (e) {
      if (isApiError(e) && e.code === 'DUPLICATE') setErrors({ name: `${room.trim()} already has a device called “${name.trim()}”.` });
      else toast.show({ message: errorMessage(e), tone: 'error' });
    }
  };

  return (
    <Sheet
      open={open}
      onOpenChange={onOpenChange}
      title={device ? 'Edit device' : 'Add device'}
      description="Simulated devices only. No real appliance is controlled."
      dirty={dirty}
      onSubmit={(e) => {
        e.preventDefault();
        void save();
      }}
      footer={
        <Button type="submit" variant="primary" fullWidth loading={add.isPending || update.isPending}>
          {device ? 'Save changes' : 'Add device'}
        </Button>
      }
    >
      <div className={styles.form}>
        <TextField
          label="Name"
          placeholder="e.g. Ceiling light"
          maxLength={40}
          value={name}
          onChange={(e) => {
            setDirty(true);
            setName(e.target.value);
          }}
          error={errors.name}
        />
        {!device ? (
          <SelectField
            label="Type"
            value={type}
            onChange={(e) => {
              setDirty(true);
              setType(e.target.value as DeviceType);
            }}
            options={(Object.keys(DEVICE_TYPE_LABELS) as DeviceType[]).map((t) => ({ value: t, label: DEVICE_TYPE_LABELS[t] }))}
          />
        ) : null}
        <TextField
          label="Room"
          placeholder="e.g. Living room"
          maxLength={40}
          list="homi-rooms"
          value={room}
          onChange={(e) => {
            setDirty(true);
            setRoom(e.target.value);
          }}
          error={errors.room}
        />
        <datalist id="homi-rooms">
          {rooms.map((r) => (
            <option key={r} value={r} />
          ))}
        </datalist>
      </div>
    </Sheet>
  );
}
