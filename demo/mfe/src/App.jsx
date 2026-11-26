import { useEffect, useState } from 'react';
import {
  acknowledge,
  confirmStep,
  getDraft,
  listProducts,
  openDraft,
  readStep,
  saveStep
} from './api.js';
import FormPanel from './FormPanel.jsx';

export default function App() {
  const [products, setProducts] = useState([]);
  const [customerId, setCustomerId] = useState('customer-1');
  const [product, setProduct] = useState(null);
  const [draft, setDraft] = useState(null);
  const [step, setStep] = useState(null);
  const [screen, setScreen] = useState('choose');
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  useEffect(() => {
    listProducts()
      .then(setProducts)
      .catch(() => setError('The engine is not responding. It has to be running on port 8080.'));
  }, []);

  async function run(action) {
    setError('');
    try {
      await action();
    } catch (caught) {
      setError(caught.message);
    }
  }

  function showStep(nextDraft, nextStep) {
    setDraft(nextDraft);
    setStep(nextStep);
    setScreen(nextDraft.status === 'PENDING_CONFIRMATION' ? 'pending' : 'step');
  }

  async function lookup() {
    await run(async () => {
      if (!product) {
        throw new Error('Choose a flow.');
      }
      const existing = await getDraft(product.productId, customerId);
      setDraft(existing);
      setStep(null);
      setNotice('');
      if (existing?.status === 'PENDING_CONFIRMATION') {
        setScreen('pending');
        return;
      }
      setScreen(existing ? 'resume' : 'missing');
    });
  }

  async function start(startFresh) {
    await run(async () => {
      const opened = await openDraft(product.productId, customerId, startFresh);
      setNotice('');
      showStep(opened.draft, opened.step);
    });
  }

  async function openReached(stepKey) {
    await run(async () => {
      const opened = await readStep(product.productId, customerId, stepKey);
      showStep(opened.draft, opened.step);
    });
  }

  async function save(answers) {
    await run(async () => {
      const saved = await saveStep(product.productId, step.stepKey, customerId, answers);
      setDraft(saved.draft);
      setNotice('Saved. The 12-hour window was renewed and the step did not advance.');
    });
  }

  async function confirm(answers) {
    await run(async () => {
      const result = await confirmStep(product.productId, step.stepKey, customerId, answers);
      setNotice('');
      if (result.pendingConfirmation) {
        setDraft(result.draft);
        setStep(null);
        setScreen('pending');
        return;
      }
      showStep(result.draft, result.step);
    });
  }

  async function closeSale() {
    await run(async () => {
      await acknowledge(product.productId, customerId);
      setDraft(null);
      setStep(null);
      setScreen('done');
    });
  }

  const furthestOrder = draft
    ? product.steps.find((item) => item.stepKey === draft.furthestStepKey)?.order ?? 1
    : 1;

  return (
    <main>
      <header>
        <p className="eyebrow">Client demo</p>
        <h1>Workflow Engine</h1>
      </header>
      {error && <p className="error">{error}</p>}
      {notice && <p className="notice">{notice}</p>}

      {screen === 'choose' && (
        <section>
          <label>
            Customer
            <input value={customerId} onChange={(event) => setCustomerId(event.target.value)} />
          </label>
          <div className="choices">
            {products.map((item) => (
              <button
                type="button"
                key={item.productId}
                className={product?.productId === item.productId ? 'selected' : ''}
                onClick={() => setProduct(item)}
              >
                <strong>{item.name}</strong>
                <span>{item.steps.length} steps</span>
              </button>
            ))}
          </div>
          <button type="button" className="primary" onClick={lookup}>Continue</button>
        </section>
      )}

      {screen === 'missing' && (
        <section>
          <h2>{product.name}</h2>
          <p>There is no draft for {customerId}.</p>
          <button type="button" className="primary" onClick={() => start(false)}>Start</button>
        </section>
      )}

      {screen === 'resume' && draft && (
        <section>
          <h2>{product.name}</h2>
          <p>There is a flow on step <strong>{draft.currentStepKey}</strong>.</p>
          <p>The data is available until {formatExpiry(draft.expiresAt)}.</p>
          <div className="actions">
            <button type="button" className="primary" onClick={() => openReached(draft.currentStepKey)}>Resume</button>
            <button type="button" onClick={() => start(true)}>Start over</button>
          </div>
        </section>
      )}

      {screen === 'step' && draft && step && (
        <section>
          <h2>{product.name}</h2>
          <p>Current step: {draft.currentStepKey}. Available until {formatExpiry(draft.expiresAt)}.</p>
          <div className="steps">
            {product.steps.map((item) => (
              <button
                type="button"
                key={item.stepKey}
                disabled={item.order > furthestOrder}
                className={item.stepKey === step.stepKey ? 'selected' : ''}
                onClick={() => openReached(item.stepKey)}
              >
                {item.order}. {item.stepKey}
              </button>
            ))}
          </div>
          <FormPanel
            key={step.stepKey}
            schema={step.formSchema}
            answers={step.answers}
            canConfirm={draft.status === 'IN_PROGRESS' && draft.currentStepKey === step.stepKey}
            onSave={save}
            onConfirm={confirm}
          />
        </section>
      )}

      {screen === 'pending' && draft && (
        <section>
          <h2>Pending close</h2>
          <p>The engine stored the answers. The draft stays in Redis until the business accepts the sale.</p>
          <Answers answers={draft.answers} />
          <div className="actions">
            <button type="button" className="primary" onClick={closeSale}>Business accepted</button>
            <button type="button" onClick={() => start(true)}>Start over</button>
          </div>
        </section>
      )}

      {screen === 'done' && (
        <section>
          <h2>Sale closed</h2>
          <p>The draft was deleted. The flow configuration stays in MongoDB.</p>
          <button type="button" className="primary" onClick={() => setScreen('choose')}>Choose another flow</button>
        </section>
      )}
    </main>
  );
}

function Answers({ answers }) {
  return (
    <ul className="answers">
      {Object.entries(answers || {}).map(([stepKey, payload]) => (
        <li key={stepKey}>
          <strong>{stepKey}</strong>
          <span>{JSON.stringify(payload)}</span>
        </li>
      ))}
    </ul>
  );
}

function formatExpiry(value) {
  if (!value) {
    return 'no date';
  }
  return new Intl.DateTimeFormat('en-US', { dateStyle: 'short', timeStyle: 'short' }).format(new Date(value));
}
