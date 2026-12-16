select cron.unschedule(jobid)
  from cron.job
 where jobname = 'cyvora-edge-worker';
