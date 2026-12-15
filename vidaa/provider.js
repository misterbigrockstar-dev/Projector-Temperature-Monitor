/* No hardware API has been verified. This is intentionally not a simulator.
 * A future model-specific approved provider must implement read(callback),
 * returning [{id, unit:"C"|"mC"|"rpm"|"%", value:number}].
 * Never infer fan RPM, scan unknown APIs, or expose device identifiers.
 */
(function(root){
 "use strict";
 root.PtmProvider={
  name:"unverified",
  read:function(callback){callback(null,[]);}
 };
}(this));
