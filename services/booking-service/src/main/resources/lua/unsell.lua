-- HUY VE DA BAN: xoa cac bit chang khoi "sold".  ARGV[1] = mask
local mask = tonumber(ARGV[1])
for _, key in ipairs(KEYS) do
  local sold = tonumber(redis.call('HGET', key, 'sold') or '0')
  redis.call('HSET', key, 'sold', bit.band(sold, bit.bnot(mask)))
end
return 0
