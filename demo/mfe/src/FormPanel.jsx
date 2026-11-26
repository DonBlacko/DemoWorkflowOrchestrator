import { useEffect, useRef, useState } from 'react';
import { Form } from '@bpmn-io/form-js-viewer';
import '@bpmn-io/form-js-viewer/dist/assets/form-js.css';

export default function FormPanel({ schema, answers, canConfirm, onSave, onConfirm }) {
  const container = useRef(null);
  const formRef = useRef(null);
  const dataRef = useRef(answers || {});
  const [validation, setValidation] = useState('');

  useEffect(() => {
    const form = new Form({ container: container.current });
    formRef.current = form;
    dataRef.current = answers || {};
    form.importSchema(schema, answers || {}).catch((error) => {
      setValidation(error.message);
    });
    form.on('changed', (event) => {
      if (event?.data) {
        dataRef.current = event.data;
      }
    });
    return () => form.destroy();
  }, [schema, answers]);

  async function confirm() {
    const result = await formRef.current.submit();
    if (result?.errors && Object.keys(result.errors).length > 0) {
      setValidation('Check the required fields before confirming.');
      return;
    }
    setValidation('');
    onConfirm(result.data);
  }

  return (
    <div className="form-panel">
      <div ref={container} />
      {validation && <p className="error">{validation}</p>}
      <div className="actions">
        <button type="button" onClick={() => onSave(dataRef.current)}>Save</button>
        {canConfirm && <button type="button" className="primary" onClick={confirm}>Confirm step</button>}
      </div>
    </div>
  );
}
